package com.campus.trade.module.user.dto;

import jakarta.validation.constraints.Size;

/**
 * 修改个人资料：只允许昵称/手机；学号、角色、状态、认证状态不可自改。
 * 字段为 null 表示不修改。
 */
public record UpdateProfileRequest(
        @Size(max = 30, message = "昵称最多 30 字")
        String nickname,

        @Size(max = 20, message = "手机号最多 20 位")
        String phone
) {
}
