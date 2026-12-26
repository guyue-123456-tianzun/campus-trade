package com.campus.trade.module.item.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("item")
public class Item {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long sellerId;
    private Long categoryId;
    private String title;
    private String description;
    private BigDecimal price;
    private BigDecimal originalPrice;
    /** 成色 1-10；列名 item_condition（避开保留字 condition） */
    private Integer itemCondition;
    private String coverUrl;
    /** 0 待审核 / 1 在售 / 2 已锁定 / 3 已售出 / 4 已下架 / 5 审核驳回 / 6 已删除 */
    private Integer status;
    private String auditRemark;
    /** 1 卖家下架 / 2 管理员强制或举报自动 / 3 交付后退款 */
    private Integer offShelfSource;
    private Integer viewCount;
    private Integer favCount;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
