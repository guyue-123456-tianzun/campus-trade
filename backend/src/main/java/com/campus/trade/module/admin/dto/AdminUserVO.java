package com.campus.trade.module.admin.dto;

import com.campus.trade.module.user.entity.User;

import java.time.LocalDateTime;

public record AdminUserVO(
        Long id,
        String studentNo,
        String nickname,
        String avatar,
        String phone,
        String email,
        String campus,
        String college,
        Integer certStatus,
        Integer role,
        Integer status,
        LocalDateTime createdAt,
        LocalDateTime lastLoginAt
) {

    public static AdminUserVO from(User u) {
        return new AdminUserVO(u.getId(), u.getStudentNo(), u.getNickname(), u.getAvatar(), u.getPhone(), u.getEmail(),
                u.getCampus(), u.getCollege(), u.getCertStatus(), u.getRole(), u.getStatus(), u.getCreatedAt(), u.getLastLoginAt());
    }
}
