package com.campus.trade.module.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RefundApplyRequest(
        @NotBlank(message = "退款理由不能为空")
        @Size(max = 200, message = "退款理由最多 200 字")
        String reason
) {
}
