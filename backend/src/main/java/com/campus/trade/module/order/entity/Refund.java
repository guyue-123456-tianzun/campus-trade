package com.campus.trade.module.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("refund")
public class Refund {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long applicantId;
    /** 申请前订单状态 20 / 30（仲裁支持卖家时回到此状态，D20） */
    private Integer fromStatus;
    private String reason;
    /** JSON 数组字符串 */
    private String images;
    /** 0 待处理 / 1 已同意 / 2 已拒绝 / 3 仲裁退款 / 4 仲裁驳回 */
    private Integer status;
    private String rejectReason;
    private Long handlerId;
    private String result;
    /** 1 处理中 / NULL 已结束（uk_refund_active 保证同单仅一个进行中退款） */
    private Integer activeFlag;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
