package com.campus.trade.module.chat.dto;

/**
 * 已读处理结果：我的精确未读数 + 对方 userId（用于向对方推送 READ_ACK）。
 */
public record ChatReadResult(Long sessionId, long unread, Long peerUserId) {
}
