package com.campus.trade.module.social.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 双向评价（uk_order_from(order_id, from_user_id) 防重复评价）。
 * T3 用于计算订单详情 allowedActions 的 REVIEW 动作；评价提交接口在 T5.1 实现。
 */
@Data
@TableName("review")
public class Review {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long fromUserId;
    private Long toUserId;
    private Integer score;
    private String tags;
    private String content;
    private String images;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
