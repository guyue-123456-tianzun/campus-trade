package com.campus.trade.module.order.dto;

import java.time.LocalDateTime;
import java.util.List;

public record RefundVO(
        Long id,
        Long orderId,
        Long applicantId,
        Integer fromStatus,
        String reason,
        List<String> images,
        Integer status,
        String statusText,
        String rejectReason,
        Long handlerId,
        String result,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
