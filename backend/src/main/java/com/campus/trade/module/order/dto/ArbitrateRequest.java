package com.campus.trade.module.order.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 管理员仲裁：supportBuyer=true 支持买家（70→80）；false 支持卖家（按 refund.from_status 回 20 或 30）。
 */
public record ArbitrateRequest(
        @NotNull(message = "裁决结果不能为空")
        Boolean supportBuyer,

        @Size(max = 200, message = "裁决说明最多 200 字")
        String remark
) {
}
