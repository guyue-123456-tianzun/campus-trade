package com.campus.trade.module.item.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 商品详情（会整体 JSON 缓存在 Redis 10 分钟 —— 需保留无参构造）。
 * 缓存内 favorited 固定为 false、viewCount 为缓存时值；响应前由 Service 用实时值覆盖。
 */
@Data
@NoArgsConstructor
public class ItemDetailVO {

    private Long id;
    private Long sellerId;
    private String sellerNickname;
    private String sellerAvatar;
    private Integer sellerCertStatus;
    private Long categoryId;
    private String categoryName;
    private String title;
    private String description;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private Integer itemCondition;
    private String coverUrl;
    private List<String> images;
    private Integer status;
    private String statusText;
    private Integer viewCount;
    private Integer favCount;
    private Boolean favorited;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
