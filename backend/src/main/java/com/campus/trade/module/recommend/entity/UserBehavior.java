package com.campus.trade.module.recommend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户行为（推荐输入）：type 1 浏览 / 2 收藏 / 3 下单；weight 1 / 3 / 5。
 * T2 先记录收藏行为，T6.1 补齐浏览/下单采集与 ItemCF。
 */
@Data
@TableName("user_behavior")
public class UserBehavior {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long itemId;
    private Integer type;
    private Integer weight;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
