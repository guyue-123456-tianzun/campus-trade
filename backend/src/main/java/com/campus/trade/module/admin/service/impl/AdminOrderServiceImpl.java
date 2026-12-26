package com.campus.trade.module.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.trade.common.enums.OrderStatusEnum;
import com.campus.trade.common.exception.BizException;
import com.campus.trade.common.result.ErrorCode;
import com.campus.trade.common.result.PageResult;
import com.campus.trade.module.admin.dto.AdminOrderMessagesVO;
import com.campus.trade.module.admin.dto.AdminOrderVO;
import com.campus.trade.module.admin.service.AdminOrderService;
import com.campus.trade.module.chat.dto.ChatMessageVO;
import com.campus.trade.module.chat.entity.ChatMessage;
import com.campus.trade.module.chat.entity.ChatSession;
import com.campus.trade.module.chat.mapper.ChatMessageMapper;
import com.campus.trade.module.chat.mapper.ChatSessionMapper;
import com.campus.trade.module.order.entity.Order;
import com.campus.trade.module.order.mapper.OrderMapper;
import com.campus.trade.module.user.entity.User;
import com.campus.trade.module.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 管理后台 · 订单（T5.3）与仲裁聊天取证（T5.4）。
 */
@Service
@RequiredArgsConstructor
public class AdminOrderServiceImpl implements AdminOrderService {

    private final OrderMapper orderMapper;
    private final UserMapper userMapper;
    private final ChatSessionMapper chatSessionMapper;
    private final ChatMessageMapper chatMessageMapper;

    @Override
    public PageResult<AdminOrderVO> list(Integer status, String keyword, long page, long size) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), 50);
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(Order::getStatus, status);
        }
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            wrapper.and(q -> q.like(Order::getOrderNo, kw).or().like(Order::getItemTitle, kw));
        }
        wrapper.orderByDesc(Order::getId);
        Page<Order> result = orderMapper.selectPage(new Page<>(safePage, safeSize), wrapper);

        Set<Long> userIds = new HashSet<>();
        for (Order o : result.getRecords()) {
            userIds.add(o.getBuyerId());
            userIds.add(o.getSellerId());
        }
        Map<Long, String> nicknames = new HashMap<>();
        if (!userIds.isEmpty()) {
            for (User u : userMapper.selectBatchIds(userIds)) {
                nicknames.put(u.getId(), u.getNickname());
            }
        }
        List<AdminOrderVO> list = result.getRecords().stream().map(o -> new AdminOrderVO(
                o.getId(), o.getOrderNo(), o.getItemId(), o.getItemTitle(), o.getItemCover(), o.getAmount(),
                o.getStatus(), OrderStatusEnum.textOf(o.getStatus()),
                o.getBuyerId(), nicknames.get(o.getBuyerId()), o.getSellerId(), nicknames.get(o.getSellerId()),
                o.getCreatedAt(), o.getPayTime(), o.getCloseDeadline())).toList();
        return PageResult.of(list, result.getTotal(), safePage, safeSize);
    }

    @Override
    public AdminOrderMessagesVO orderMessages(Long orderId, Long lastId, Integer size) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        int safeSize = Math.min(Math.max(size == null ? 20 : size, 1), 100);
        long a = Math.min(order.getBuyerId(), order.getSellerId());
        long b = Math.max(order.getBuyerId(), order.getSellerId());
        ChatSession session = chatSessionMapper.selectOne(new LambdaQueryWrapper<ChatSession>()
                .eq(ChatSession::getUserA, a)
                .eq(ChatSession::getUserB, b)
                .eq(ChatSession::getItemId, order.getItemId()));
        if (session == null) {
            return new AdminOrderMessagesVO(orderId, null, order.getBuyerId(), order.getSellerId(), List.of(), false);
        }
        LambdaQueryWrapper<ChatMessage> wrapper = new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getSessionId, session.getId());
        if (lastId != null && lastId > 0) {
            wrapper.lt(ChatMessage::getId, lastId);
        }
        wrapper.orderByDesc(ChatMessage::getId).last("LIMIT " + (safeSize + 1));
        List<ChatMessage> rows = chatMessageMapper.selectList(wrapper);
        boolean hasMore = rows.size() > safeSize;
        if (hasMore) {
            rows = new ArrayList<>(rows.subList(0, safeSize));
        }
        List<ChatMessageVO> messages = rows.stream().map(m -> new ChatMessageVO(
                m.getId(), m.getSessionId(), m.getFromUser(), m.getToUser(), m.getType(), m.getContent(),
                m.getStatus(), m.getClientMsgId(), m.getCreatedAt())).toList();
        return new AdminOrderMessagesVO(orderId, session.getId(), order.getBuyerId(), order.getSellerId(), messages, hasMore);
    }
}
