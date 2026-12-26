package com.campus.trade.module.item.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 我的商品列表项（含审核意见与下架来源，供卖家决定能否编辑 / 重新上架 / 删除）。
 */
public record MyItemVO(
        Long id,
        String title,
        String coverUrl,
        BigDecimal price,
        Integer status,
        String statusText,
        String auditRemark,
        Integer offShelfSource,
        String offShelfSourceText,
        Integer viewCount,
        Integer favCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
