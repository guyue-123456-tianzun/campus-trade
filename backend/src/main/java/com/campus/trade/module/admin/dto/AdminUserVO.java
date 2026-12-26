package com.campus.trade.module.admin.dto;

import com.campus.trade.module.user.entity.User;

import java.time.LocalDateTime;

public record AdminUserVO(
        Long id,
        String studentNo,
        String nickname,
        String phone,
        Integer certStatus,
        Integer role,
        Integer status
) {

    public static AdminUserVO from(User u) {
        return new AdminUserVO(u.getId(), u.getStudentNo(), u.getNickname(), u.getPhone(),
                u.getCertStatus(), u.getRole(), u.getStatus());
    }
}
