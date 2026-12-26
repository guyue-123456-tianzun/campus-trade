package com.campus.trade.module.chat.service;

import com.campus.trade.module.chat.dto.ChatMessagePageVO;
import com.campus.trade.module.chat.dto.ChatMessageVO;
import com.campus.trade.module.chat.dto.ChatReadResult;
import com.campus.trade.module.chat.dto.ChatSendRequest;
import com.campus.trade.module.chat.dto.ChatSessionCreateRequest;
import com.campus.trade.module.chat.dto.ChatSessionVO;

import java.util.List;

public interface ChatService {

    /** 发送文本消息（WS TEXT 与 HTTP 兜底共用） */
    ChatMessageVO send(Long fromUserId, ChatSendRequest request);

    /** 发起会话（user_a < user_b + item_id）；新建会话时自动发送商品卡片（type=3） */
    ChatSessionVO openSession(Long userId, ChatSessionCreateRequest request);

    List<ChatSessionVO> listSessions(Long userId);

    /** lastId 历史分页（降序）或 sinceId 增量（升序） */
    ChatMessagePageVO listMessages(Long userId, Long sessionId, Long lastId, Long sinceId, Integer size);

    /** 重连按会话游标补拉（id > sinceId 升序，最多 100 条） */
    ChatMessagePageVO sync(Long userId, Long sessionId, Long sinceId);

    /** 已读 + 精确清零未读（D28） */
    ChatReadResult markRead(Long userId, Long sessionId, Long lastMsgId);

    long unreadCount(Long userId);

    /** 订单状态变更等系统消息（type=5，from_user=0） */
    void sendSystemMessage(Long userAId, Long userBId, Long itemId, Long toUserId, String content);
}
