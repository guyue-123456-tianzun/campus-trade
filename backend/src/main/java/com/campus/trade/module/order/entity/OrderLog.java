package com.campus.trade.module.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("order_log")
public class OrderLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Integer fromStatus;
    private Integer toStatus;
    private Long operatorId;
    /** 0 买家 / 1 卖家 / 2 管理员 / 3 系统 */
    private Integer operatorRole;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
