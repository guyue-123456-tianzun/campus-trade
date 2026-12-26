package com.campus.trade.module.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "学号不能为空")
        @Pattern(regexp = "^[A-Za-z0-9]{3,20}$", message = "学号需为 3-20 位字母或数字")
        String studentNo,

        @NotBlank(message = "密码不能为空")
        @Size(min = 6, max = 32, message = "密码长度需为 6-32 位")
        String password,

        @Size(max = 30, message = "昵称最多 30 字")
        String nickname,

        @Size(max = 30, message = "校区最多 30 字")
        String campus,

        @Size(max = 50, message = "学院最多 50 字")
        String college,

        @Size(max = 20, message = "手机号最多 20 位")
        String phone,

        @Email(message = "邮箱格式不正确")
        @Size(max = 100, message = "邮箱最多 100 字")
        String email
) {
}
