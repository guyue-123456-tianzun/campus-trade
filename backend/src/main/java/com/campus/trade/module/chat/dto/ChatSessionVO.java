package com.campus.trade.module.chat.dto;

import java.time.LocalDateTime;

/**
 * 会话列表项（以当前用户视角：peer 为对方，unread 为我的未读数）。
 */
public record ChatSessionVO(
        Long id,
        Long peerId,
        String peerNickname,
        String peerAvatar,
        Long itemId,
        String itemTitle,
        String itemCover,
        String lastMsg,
        LocalDateTime lastTime,
        Integer unread,
        LocalDateTime createdAt
) {
}
