package com.campus.trade.module.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("orders")
public class Order {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long itemId;
    private Long buyerId;
    private Long sellerId;
    /** 下单时快照 */
    private String itemTitle;
    private String itemCover;
    private BigDecimal amount;
    /** 10 待付款 / 20 待交付 / 30 待确认 / 40 已完成 / 60 退款中 / 70 仲裁中 / 80 已退款 / 90 已取消 */
    private Integer status;
    private String pickupCode;
    /** 1 进行中 / NULL 已结束（配合 uk_item_active 防同商品双活单） */
    private Integer activeFlag;
    private LocalDateTime closeDeadline;
    private LocalDateTime payTime;
    private LocalDateTime deliverTime;
    private LocalDateTime confirmTime;
    private LocalDateTime cancelTime;
    private String cancelReason;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
