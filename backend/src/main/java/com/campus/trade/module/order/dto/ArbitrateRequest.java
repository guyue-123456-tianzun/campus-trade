package com.campus.trade.module.order.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 管理员仲裁：支持买家（退款 70→80）或支持卖家（按 from_status 回到 20 / 30）。
 */
public record ArbitrateRequest(
        @NotNull(message = "裁决结果不能为空")
        Boolean supportBuyer
) {
}
