package com.campus.trade.module.chat.dto;

import java.time.LocalDateTime;

/**
 * 聊天消息 VO。type: 1 文本 / 3 商品卡片（content 为 JSON）/ 5 系统消息；status 仅 0 已发送 / 2 已读。
 */
public record ChatMessageVO(
        Long id,
        Long sessionId,
        Long fromUserId,
        Long toUserId,
        Integer type,
        String content,
        Integer status,
        String clientMsgId,
        LocalDateTime createdAt
) {
}
