package com.campus.trade.module.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record VerifyPickupCodeRequest(
        @NotBlank(message = "取货码不能为空")
        @Pattern(regexp = "^\\d{6}$", message = "取货码为 6 位数字")
        String code
) {
}
