package com.campus.trade.module.item.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 管理后台商品列表项（含待审核）。
 */
public record AdminItemVO(
        Long id,
        Long sellerId,
        String sellerNickname,
        String title,
        String coverUrl,
        BigDecimal price,
        Integer status,
        String statusText,
        String auditRemark,
        Integer offShelfSource,
        LocalDateTime createdAt
) {
}
