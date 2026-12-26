package com.campus.trade.module.user.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * 模拟充值：单笔 0.01 ~ 1000.00，最多两位小数。
 */
public record RechargeRequest(
        @NotNull(message = "充值金额不能为空")
        @DecimalMin(value = "0.01", message = "充值金额至少 0.01")
        @DecimalMax(value = "1000.00", message = "单笔充值金额不能超过 1000.00")
        @Digits(integer = 8, fraction = 2, message = "金额最多两位小数")
        BigDecimal amount
) {
}
