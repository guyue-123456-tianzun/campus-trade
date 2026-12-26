package com.campus.trade.module.social.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 举报：target_type 1 商品 / 2 用户 / 3 评价；reason 1 虚假描述 / 2 违禁品 / 3 价格欺诈 / 4 骚扰 / 5 其他；
 * status 0 待处理 / 1 成立 / 2 不成立；uk_target_reporter 防同一用户重复举报。
 */
@Data
@TableName("report")
public class Report {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Integer targetType;
    private Long targetId;
    private Long reporterId;
    private Integer reason;
    private String detail;
    private String images;
    private Integer status;
    private String result;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
