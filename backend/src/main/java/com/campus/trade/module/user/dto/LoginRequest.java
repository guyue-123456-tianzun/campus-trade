package com.campus.trade.module.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "学号不能为空")
        String studentNo,

        @NotBlank(message = "密码不能为空")
        @Size(max = 32, message = "密码最多 32 位")
        String password
) {
}
