package com.campus.trade.module.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 管理后台 · 退款/仲裁列表项（含订单与买卖双方信息）。
 */
public record AdminRefundVO(
        Long id,
        Long orderId,
        String orderNo,
        Integer orderStatus,
        String orderStatusText,
        Long buyerId,
        String buyerNickname,
        Long sellerId,
        String sellerNickname,
        String itemTitle,
        BigDecimal amount,
        Integer fromStatus,
        String reason,
        List<String> images,
        Integer status,
        String statusText,
        String rejectReason,
        String result,
        LocalDateTime createdAt
) {
}
