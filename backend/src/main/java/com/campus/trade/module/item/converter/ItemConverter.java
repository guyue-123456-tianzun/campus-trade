package com.campus.trade.module.item.converter;

import com.campus.trade.common.enums.ItemStatusEnum;
import com.campus.trade.common.enums.OffShelfSourceEnum;
import com.campus.trade.common.util.HighlightUtil;
import com.campus.trade.module.item.dto.AdminItemVO;
import com.campus.trade.module.item.dto.ItemListVO;
import com.campus.trade.module.item.dto.MyItemVO;
import com.campus.trade.module.item.entity.Item;

import java.util.List;

public final class ItemConverter {

    private ItemConverter() {
    }

    public static ItemListVO toListVO(Item item, List<String> terms, boolean favorited) {
        String desc = item.getDescription() == null ? "" : item.getDescription();
        String snippet = HighlightUtil.snippet(desc, terms, 100);
        List<HighlightUtil.Range> titleHighlights = terms.isEmpty() ? List.of() : HighlightUtil.findRanges(item.getTitle(), terms);
        List<HighlightUtil.Range> descHighlights = terms.isEmpty() ? List.of() : HighlightUtil.findRanges(snippet, terms);
        return new ItemListVO(
                item.getId(),
                item.getSellerId(),
                item.getCategoryId(),
                item.getTitle(),
                titleHighlights,
                snippet,
                descHighlights,
                item.getPrice(),
                item.getOriginalPrice(),
                item.getItemCondition(),
                item.getCoverUrl(),
                item.getStatus(),
                ItemStatusEnum.textOf(item.getStatus()),
                item.getViewCount(),
                item.getFavCount(),
                favorited,
                item.getCreatedAt()
        );
    }

    public static MyItemVO toMyItemVO(Item item) {
        return new MyItemVO(
                item.getId(),
                item.getTitle(),
                item.getCoverUrl(),
                item.getPrice(),
                item.getStatus(),
                ItemStatusEnum.textOf(item.getStatus()),
                item.getAuditRemark(),
                item.getOffShelfSource(),
                OffShelfSourceEnum.textOf(item.getOffShelfSource()),
                item.getViewCount(),
                item.getFavCount(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }

    public static AdminItemVO toAdminItemVO(Item item, String sellerNickname) {
        return new AdminItemVO(
                item.getId(),
                item.getSellerId(),
                sellerNickname,
                item.getTitle(),
                item.getCoverUrl(),
                item.getPrice(),
                item.getStatus(),
                ItemStatusEnum.textOf(item.getStatus()),
                item.getAuditRemark(),
                item.getOffShelfSource(),
                item.getCreatedAt()
        );
    }
}
