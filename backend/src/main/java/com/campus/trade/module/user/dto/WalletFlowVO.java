package com.campus.trade.module.user.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record WalletFlowVO(
        Long id,
        Long orderId,
        Integer type,
        String typeText,
        BigDecimal amount,
        BigDecimal balanceAfter,
        String remark,
        LocalDateTime createdAt
) {
}
