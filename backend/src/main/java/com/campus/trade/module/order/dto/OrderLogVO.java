package com.campus.trade.module.order.dto;

import java.time.LocalDateTime;

public record OrderLogVO(
        Long id,
        Integer fromStatus,
        Integer toStatus,
        Long operatorId,
        Integer operatorRole,
        String remark,
        LocalDateTime createdAt
) {
}
