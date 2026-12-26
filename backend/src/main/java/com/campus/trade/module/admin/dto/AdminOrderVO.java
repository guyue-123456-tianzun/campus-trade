package com.campus.trade.module.admin.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminOrderVO(
        Long id,
        String orderNo,
        Long itemId,
        String itemTitle,
        BigDecimal amount,
        Integer status,
        String statusText,
        Long buyerId,
        String buyerNickname,
        Long sellerId,
        String sellerNickname
) {
}
