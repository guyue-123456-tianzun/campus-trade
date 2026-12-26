package com.campus.trade.module.item.dto;

import java.math.BigDecimal;

/**
 * 我的商品列表项。
 */
public record MyItemVO(
        Long id,
        String title,
        BigDecimal price,
        Integer status,
        String statusText
) {
}
