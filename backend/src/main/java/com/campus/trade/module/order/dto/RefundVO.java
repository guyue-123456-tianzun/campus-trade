package com.campus.trade.module.order.dto;

import java.time.LocalDateTime;

public record RefundVO(
        Long id,
        Long orderId,
        Long applicantId,
        Integer fromStatus,
        String reason,
        Integer status,
        String statusText,
        Long handlerId
) {
}
