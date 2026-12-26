package com.campus.trade.module.item.dto;

import java.math.BigDecimal;

/**
 * 管理后台商品列表项（含待审核）。
 */
public record AdminItemVO(
        Long id,
        Long sellerId,
        String sellerNickname,
        String title,
        BigDecimal price,
        Integer status,
        String statusText
) {
}
