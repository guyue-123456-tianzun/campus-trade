package com.campus.trade.module.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 资金流水：只增不改、永不删除；balance_after 由 SELECT ... FOR UPDATE 当前读得到（D21）。
 */
@Data
@TableName("wallet_flow")
public class WalletFlow {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long orderId;
    /** 1 充值 / 2 支付冻结 / 3 结算收入 / 4 退款 / 5 平台手续费（占位） */
    private Integer type;
    private BigDecimal amount;
    private BigDecimal balanceAfter;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
