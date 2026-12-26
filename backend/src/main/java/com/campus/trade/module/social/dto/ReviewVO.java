package com.campus.trade.module.social.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ReviewVO(
        Long id,
        Long orderId,
        Long fromUserId,
        String fromNickname,
        Long toUserId,
        Integer score,
        List<String> tags,
        String content,
        List<String> images,
        LocalDateTime createdAt
) {
}
