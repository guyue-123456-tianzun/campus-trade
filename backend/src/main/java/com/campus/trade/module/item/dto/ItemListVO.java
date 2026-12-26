package com.campus.trade.module.item.dto;

import com.campus.trade.common.util.HighlightUtil;
import com.campus.trade.module.item.entity.Item;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 商品列表项（公开列表 / 搜索 / 收藏列表共用）。
 * 高亮区间 [{start,end}] 由后端计算，前端用 {{ }} 分段渲染（禁用 v-html，D11）。
 */
public record ItemListVO(
        Long id,
        Long sellerId,
        Long categoryId,
        String title,
        List<HighlightUtil.Range> titleHighlights,
        String descriptionSnippet,
        List<HighlightUtil.Range> descriptionHighlights,
        BigDecimal price,
        BigDecimal originalPrice,
        Integer itemCondition,
        String coverUrl,
        Integer status,
        String statusText,
        Integer viewCount,
        Integer favCount,
        Boolean favorited,
        LocalDateTime createdAt
) {
}
