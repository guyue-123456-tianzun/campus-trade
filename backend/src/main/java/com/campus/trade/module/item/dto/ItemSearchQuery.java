package com.campus.trade.module.item.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 搜索/列表查询内部对象（供 ItemMapper.xml 使用；sort/keywordMode 已由 Service 归一化）。
 */
@Data
public class ItemSearchQuery {

    private List<Long> categoryIds;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    /** NONE / FULLTEXT / LIKE */
    private String keywordMode;
    /** FULLTEXT：已做同义词扩展的查询串 */
    private String fulltextQuery;
    /** LIKE：原始关键词 */
    private String likeKeyword;
    /** latest / price_asc / price_desc / hot / relevance */
    private String sort;
}
