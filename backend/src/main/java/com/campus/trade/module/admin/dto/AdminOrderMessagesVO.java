package com.campus.trade.module.admin.dto;

import com.campus.trade.module.chat.dto.ChatMessageVO;

import java.util.List;

/**
 * 仲裁聊天取证（D27）：只读、仅返回该订单 buyer↔seller 关于该 item 的唯一会话消息；
 * 无会话时 sessionId 为 null、messages 为空。
 */
public record AdminOrderMessagesVO(
        Long orderId,
        Long sessionId,
        Long buyerId,
        Long sellerId,
        List<ChatMessageVO> messages,
        boolean hasMore
) {
}
