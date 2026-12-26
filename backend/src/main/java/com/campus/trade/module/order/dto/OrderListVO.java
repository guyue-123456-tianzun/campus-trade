package com.campus.trade.module.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderListVO(
        Long id,
        String orderNo,
        Long itemId,
        String itemTitle,
        BigDecimal amount,
        Integer status,
        String statusText,
        Long counterpartyId,
        String counterpartyNickname
) {
}
