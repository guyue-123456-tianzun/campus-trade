package com.campus.trade.module.chat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.trade.common.exception.BizException;
import com.campus.trade.common.result.ErrorCode;
import com.campus.trade.infra.SensitiveWordService;
import com.campus.trade.module.chat.dto.ChatMessagePageVO;
import com.campus.trade.module.chat.dto.ChatMessageVO;
import com.campus.trade.module.chat.dto.ChatReadResult;
import com.campus.trade.module.chat.dto.ChatSendRequest;
import com.campus.trade.module.chat.dto.ChatSessionCreateRequest;
import com.campus.trade.module.chat.dto.ChatSessionVO;
import com.campus.trade.module.chat.entity.ChatMessage;
import com.campus.trade.module.chat.entity.ChatSession;
import com.campus.trade.module.chat.mapper.ChatMessageMapper;
import com.campus.trade.module.chat.mapper.ChatSessionMapper;
import com.campus.trade.module.chat.service.ChatService;
import com.campus.trade.module.chat.session.SessionManager;
import com.campus.trade.module.item.entity.Item;
import com.campus.trade.module.item.mapper.ItemMapper;
import com.campus.trade.module.user.entity.User;
import com.campus.trade.module.user.mapper.UserMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 即时通讯（spec §13）：
 * - 先落库再推送；clientMsgId 唯一索引幂等；顺序按自增 id；
 * - 双通道限流（每用户 10 条/10 秒；同会话 30 条/分钟，WS 与 HTTP 共用）；
 * - 敏感词替换为 *（不阻断）；status 仅 0 已发送 / 2 已读；
 * - 推送在事务提交后执行（afterCommit），避免回滚造成"推了但没存"。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    public static final long SYSTEM_FROM_USER = 0L;
    private static final int DEFAULT_SIZE = 20;
    private static final int SYNC_SIZE = 100;
    private static final int MAX_SIZE = 100;
    private static final int SUMMARY_MAX = 200;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ChatSessionMapper chatSessionMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final UserMapper userMapper;
    private final ItemMapper itemMapper;
    private final SensitiveWordService sensitiveWordService;
    private final SessionManager sessionManager;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    // ===================== 发送 =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ChatMessageVO send(Long fromUserId, ChatSendRequest req) {
        if (fromUserId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        Long toUserId = req.getToUserId();
        if (toUserId == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "接收人不能为空");
        }
        if (toUserId.equals(fromUserId)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "不能给自己发消息");
        }
        String raw = req.getContent() == null ? "" : req.getContent().trim();
        if (raw.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "消息内容不能为空");
        }
        if (raw.length() > 2000) {
            throw new BizException(ErrorCode.MESSAGE_TOO_LONG);
        }
        String clientMsgId = req.getClientMsgId() == null ? "" : req.getClientMsgId().trim();
        if (clientMsgId.isEmpty() || clientMsgId.length() > 64) {
            throw new BizException(ErrorCode.PARAM_INVALID, "clientMsgId 不合法");
        }

        // 限流①：每用户 10 条/10 秒（先于入库；重复发送尝试也计数）
        rateLimit("chat:rate:user:" + fromUserId, 10, 10, "消息发送过快，请稍后再试");
        User toUser = userMapper.selectById(toUserId);
        if (toUser == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "对方用户不存在");
        }

        // 敏感词：不阻断，命中字符替换为 *
        String content = sensitiveWordService.replace(raw);
        long itemId = req.getItemId() == null || req.getItemId() < 0 ? 0L : req.getItemId();
        ChatSession session = getOrCreateSession(fromUserId, toUserId, itemId);

        // 限流②：同一会话 30 条/分钟
        rateLimit("chat:rate:session:" + session.getId(), 60, 30, "消息发送过快，请稍后再试");

        ChatMessage msg = new ChatMessage();
        msg.setSessionId(session.getId());
        msg.setFromUser(fromUserId);
        msg.setToUser(toUserId);
        msg.setType(1);
        msg.setContent(content);
        msg.setClientMsgId(clientMsgId);
        msg.setStatus(0);
        msg.setIsRecalled(0);
        LocalDateTime now = LocalDateTime.now();
        msg.setCreatedAt(now);
        msg.setUpdatedAt(now);
        try {
            chatMessageMapper.insert(msg);
        } catch (DuplicateKeyException e) {
            // 幂等：同一 clientMsgId 重发 → 返回已存在那条，不重复落库、不重复加未读、不重复推送
            ChatMessage existing = chatMessageMapper.selectOne(new LambdaQueryWrapper<ChatMessage>()
                    .eq(ChatMessage::getClientMsgId, clientMsgId));
            if (existing == null) {
                throw new BizException(ErrorCode.SYSTEM_BUSY);
            }
            if (!existing.getFromUser().equals(fromUserId) || !existing.getToUser().equals(toUserId)) {
                throw new BizException(ErrorCode.PARAM_INVALID, "clientMsgId 冲突，请更换后重试");
            }
            return toMessageVO(existing);
        }

        updateSessionAfterMessage(session, msg, toUserId, summary(content));
        pushNewMessage(session.getId(), msg);
        return toMessageVO(msg);
    }

    // ===================== 会话 =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ChatSessionVO openSession(Long userId, ChatSessionCreateRequest req) {
        Long target = req.getTargetUserId();
        if (target == null || target.equals(userId)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "不能和自己发起会话");
        }
        User targetUser = userMapper.selectById(target);
        if (targetUser == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "对方用户不存在");
        }
        long itemId = req.getItemId() == null || req.getItemId() < 0 ? 0L : req.getItemId();
        Item item = null;
        if (itemId > 0) {
            item = itemMapper.selectById(itemId);
            if (item == null) {
                throw new BizException(ErrorCode.ITEM_NOT_FOUND);
            }
        }
        ChatSession session = findSession(userId, target, itemId);
        boolean created = false;
        if (session == null) {
            session = createSession(userId, target, itemId);
            created = true;
        }
        // 「联系卖家」新建会话时自动发出商品卡片消息（type=3，content 为 JSON）
        if (created && item != null) {
            String cardJson = buildItemCardJson(item);
            ChatMessage card = newChatMessage(session.getId(), userId, target, 3, cardJson, "card-" + UUID.randomUUID());
            chatMessageMapper.insert(card);
            updateSessionAfterMessage(session, card, target, "[商品] " + item.getTitle());
            pushNewMessage(session.getId(), card);
        }
        return toSessionVO(chatSessionMapper.selectById(session.getId()), userId);
    }

    private String buildItemCardJson(Item item) {
        Map<String, Object> card = new LinkedHashMap<>();
        card.put("itemId", item.getId());
        card.put("title", item.getTitle());
        card.put("cover", item.getCoverUrl() == null ? "" : item.getCoverUrl());
        card.put("price", item.getPrice() == null ? "0.00" : item.getPrice().toPlainString());
        card.put("status", item.getStatus());
        return toJson(card);
    }

    @Override
    public List<ChatSessionVO> listSessions(Long userId) {
        List<ChatSession> sessions = chatSessionMapper.selectList(new LambdaQueryWrapper<ChatSession>()
                .and(w -> w.eq(ChatSession::getUserA, userId).or().eq(ChatSession::getUserB, userId))
                .orderByDesc(ChatSession::getLastTime)
                .orderByDesc(ChatSession::getId)
                .last("LIMIT 100"));
        if (sessions.isEmpty()) {
            return List.of();
        }
        Set<Long> peerIds = new HashSet<>();
        Set<Long> itemIds = new HashSet<>();
        for (ChatSession s : sessions) {
            peerIds.add(peerOf(s, userId));
            if (s.getItemId() != null && s.getItemId() > 0) {
                itemIds.add(s.getItemId());
            }
        }
        Map<Long, User> users = new HashMap<>();
        if (!peerIds.isEmpty()) {
            for (User u : userMapper.selectBatchIds(peerIds)) {
                users.put(u.getId(), u);
            }
        }
        Map<Long, Item> items = new HashMap<>();
        if (!itemIds.isEmpty()) {
            for (Item it : itemMapper.selectBatchIds(itemIds)) {
                items.put(it.getId(), it);
            }
        }
        List<ChatSessionVO> result = new ArrayList<>();
        for (ChatSession s : sessions) {
            Long peerId = peerOf(s, userId);
            User peer = users.get(peerId);
            Item item = s.getItemId() != null && s.getItemId() > 0 ? items.get(s.getItemId()) : null;
            int unread = userId.equals(s.getUserA()) ? nz(s.getUnreadA()) : nz(s.getUnreadB());
            result.add(new ChatSessionVO(
                    s.getId(), peerId,
                    peer == null ? null : peer.getNickname(), peer == null ? null : peer.getAvatar(),
                    s.getItemId(),
                    item == null ? null : item.getTitle(), item == null ? null : item.getCoverUrl(),
                    s.getLastMsg(), s.getLastTime(), unread, s.getCreatedAt()));
        }
        return result;
    }

    private ChatSessionVO toSessionVO(ChatSession s, Long viewerId) {
        Long peerId = peerOf(s, viewerId);
        User peer = userMapper.selectById(peerId);
        Item item = s.getItemId() != null && s.getItemId() > 0 ? itemMapper.selectById(s.getItemId()) : null;
        int unread = viewerId.equals(s.getUserA()) ? nz(s.getUnreadA()) : nz(s.getUnreadB());
        return new ChatSessionVO(
                s.getId(), peerId,
                peer == null ? null : peer.getNickname(), peer == null ? null : peer.getAvatar(),
                s.getItemId(),
                item == null ? null : item.getTitle(), item == null ? null : item.getCoverUrl(),
                s.getLastMsg(), s.getLastTime(), unread, s.getCreatedAt());
    }

    // ===================== 消息查询 / 补拉 =====================

    @Override
    public ChatMessagePageVO listMessages(Long userId, Long sessionId, Long lastId, Long sinceId, Integer size) {
        requireParticipant(sessionId, userId);
        int safeSize = Math.min(Math.max(size == null ? DEFAULT_SIZE : size, 1), MAX_SIZE);
        if (sinceId != null) {
            return querySince(sessionId, sinceId, safeSize);
        }
        LambdaQueryWrapper<ChatMessage> wrapper = new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getSessionId, sessionId);
        if (lastId != null && lastId > 0) {
            wrapper.lt(ChatMessage::getId, lastId);
        }
        wrapper.orderByDesc(ChatMessage::getId).last("LIMIT " + (safeSize + 1));
        List<ChatMessage> rows = chatMessageMapper.selectList(wrapper);
        boolean hasMore = rows.size() > safeSize;
        if (hasMore) {
            rows = new ArrayList<>(rows.subList(0, safeSize));
        }
        return new ChatMessagePageVO(rows.stream().map(this::toMessageVO).toList(), hasMore);
    }

    @Override
    public ChatMessagePageVO sync(Long userId, Long sessionId, Long sinceId) {
        requireParticipant(sessionId, userId);
        return querySince(sessionId, sinceId == null ? 0L : sinceId, SYNC_SIZE);
    }

    private ChatMessagePageVO querySince(Long sessionId, long sinceId, int size) {
        List<ChatMessage> rows = chatMessageMapper.selectList(new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getSessionId, sessionId)
                .gt(ChatMessage::getId, sinceId)
                .orderByAsc(ChatMessage::getId)
                .last("LIMIT " + (size + 1)));
        boolean hasMore = rows.size() > size;
        if (hasMore) {
            rows = new ArrayList<>(rows.subList(0, size));
        }
        return new ChatMessagePageVO(rows.stream().map(this::toMessageVO).toList(), hasMore);
    }

    // ===================== 已读 / 未读 =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ChatReadResult markRead(Long userId, Long sessionId, Long lastMsgId) {
        ChatSession session = requireParticipant(sessionId, userId);
        long last = lastMsgId == null || lastMsgId < 0 ? 0L : lastMsgId;
        if (last > 0) {
            chatMessageMapper.markRead(sessionId, userId, last);
        }
        chatSessionMapper.clearUnread(sessionId, userId, last);
        long unread = chatMessageMapper.countUnreadAfter(sessionId, userId, last);
        Long peerId = peerOf(session, userId);
        if (peerId != null) {
            Map<String, Object> ack = new LinkedHashMap<>();
            ack.put("type", "READ_ACK");
            ack.put("sessionId", sessionId);
            ack.put("unread", unread);
            String frame = toJson(ack);
            afterCommit(() -> sessionManager.sendToUser(peerId, frame));
        }
        return new ChatReadResult(sessionId, unread, peerId);
    }

    @Override
    public long unreadCount(Long userId) {
        return chatSessionMapper.sumUnread(userId);
    }

    // ===================== 系统消息 =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sendSystemMessage(Long userAId, Long userBId, Long itemId, Long toUserId, String content) {
        if (userAId == null || userBId == null || toUserId == null || content == null || content.isBlank()) {
            return;
        }
        ChatSession session = getOrCreateSession(userAId, userBId, itemId == null ? 0L : itemId);
        String c = content.trim();
        if (c.length() > 2000) {
            c = c.substring(0, 2000);
        }
        ChatMessage msg = newChatMessage(session.getId(), SYSTEM_FROM_USER, toUserId, 5, c, "sys-" + UUID.randomUUID());
        try {
            chatMessageMapper.insert(msg);
        } catch (DuplicateKeyException e) {
            return;
        }
        updateSessionAfterMessage(session, msg, toUserId, summary(c));
        pushNewMessage(session.getId(), msg);
    }

    // ===================== 私有辅助 =====================

    private ChatMessage newChatMessage(Long sessionId, Long fromUser, Long toUser, int type, String content, String clientMsgId) {
        ChatMessage msg = new ChatMessage();
        msg.setSessionId(sessionId);
        msg.setFromUser(fromUser);
        msg.setToUser(toUser);
        msg.setType(type);
        msg.setContent(content);
        msg.setClientMsgId(clientMsgId);
        msg.setStatus(0);
        msg.setIsRecalled(0);
        LocalDateTime now = LocalDateTime.now();
        msg.setCreatedAt(now);
        msg.setUpdatedAt(now);
        return msg;
    }

    private void updateSessionAfterMessage(ChatSession session, ChatMessage msg, Long recipientId, String summary) {
        int incA = recipientId.equals(session.getUserA()) ? 1 : 0;
        int incB = 1 - incA;
        chatSessionMapper.touch(session.getId(), summary, incA, incB);
    }

    private void pushNewMessage(Long sessionId, ChatMessage msg) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("msgId", msg.getId());
        data.put("sessionId", sessionId);
        data.put("fromUserId", msg.getFromUser());
        data.put("toUserId", msg.getToUser());
        data.put("type", msg.getType());
        data.put("content", msg.getContent());
        data.put("time", msg.getCreatedAt() == null ? null : msg.getCreatedAt().format(FMT));
        Map<String, Object> frame = new LinkedHashMap<>();
        frame.put("type", "NEW_MSG");
        frame.put("data", data);
        String json = toJson(frame);
        afterCommit(() -> sessionManager.sendToUser(msg.getToUser(), json));
    }

    private ChatSession getOrCreateSession(Long u1, Long u2, long itemId) {
        ChatSession existing = findSession(u1, u2, itemId);
        return existing != null ? existing : createSession(u1, u2, itemId);
    }

    private ChatSession findSession(Long u1, Long u2, long itemId) {
        long a = Math.min(u1, u2);
        long b = Math.max(u1, u2);
        return chatSessionMapper.selectOne(new LambdaQueryWrapper<ChatSession>()
                .eq(ChatSession::getUserA, a)
                .eq(ChatSession::getUserB, b)
                .eq(ChatSession::getItemId, itemId));
    }

    private ChatSession createSession(Long u1, Long u2, long itemId) {
        long a = Math.min(u1, u2);
        long b = Math.max(u1, u2);
        ChatSession s = new ChatSession();
        s.setUserA(a);
        s.setUserB(b);
        s.setItemId(itemId);
        s.setUnreadA(0);
        s.setUnreadB(0);
        s.setLastTime(LocalDateTime.now());
        try {
            chatSessionMapper.insert(s);
            return chatSessionMapper.selectById(s.getId());
        } catch (DuplicateKeyException e) {
            ChatSession existing = findSession(a, b, itemId);
            if (existing == null) {
                throw new BizException(ErrorCode.SYSTEM_BUSY);
            }
            return existing;
        }
    }

    private ChatSession requireParticipant(Long sessionId, Long userId) {
        ChatSession session = chatSessionMapper.selectById(sessionId);
        if (session == null || userId == null || !isParticipant(session, userId)) {
            throw new BizException(ErrorCode.SESSION_NOT_FOUND);
        }
        return session;
    }

    private boolean isParticipant(ChatSession session, Long userId) {
        return userId.equals(session.getUserA()) || userId.equals(session.getUserB());
    }

    private Long peerOf(ChatSession session, Long userId) {
        if (userId.equals(session.getUserA())) {
            return session.getUserB();
        }
        if (userId.equals(session.getUserB())) {
            return session.getUserA();
        }
        return null;
    }

    private ChatMessageVO toMessageVO(ChatMessage m) {
        return new ChatMessageVO(m.getId(), m.getSessionId(), m.getFromUser(), m.getToUser(), m.getType(),
                m.getContent(), m.getStatus(), m.getClientMsgId(), m.getCreatedAt());
    }

    private String summary(String content) {
        String s = content.replace('\n', ' ').trim();
        return s.length() > SUMMARY_MAX ? s.substring(0, SUMMARY_MAX) : s;
    }

    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    try {
                        action.run();
                    } catch (Exception e) {
                        log.warn("事务提交后推送失败: {}", e.getMessage());
                    }
                }
            });
        } else {
            try {
                action.run();
            } catch (Exception e) {
                log.warn("推送失败: {}", e.getMessage());
            }
        }
    }

    private void rateLimit(String key, int windowSeconds, long max, String message) {
        try {
            Long count = redis.opsForValue().increment(key);
            if (count != null && count == 1) {
                redis.expire(key, Duration.ofSeconds(windowSeconds));
            }
            if (count != null && count > max) {
                throw new BizException(ErrorCode.CHAT_TOO_FAST, message);
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Redis 不可用，跳过频率限制 key={}: {}", key, e.getMessage());
        }
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }

    private int nz(Integer value) {
        return value == null ? 0 : value;
    }
}
