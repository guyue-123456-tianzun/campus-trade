package com.campus.trade.module.user.dto;

import com.campus.trade.module.user.entity.User;

import java.time.LocalDateTime;

/**
 * 当前用户信息（只暴露安全字段，绝不含 passwordHash）。
 */
public record UserVO(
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
        LocalDateTime createdAt
) {

    public static UserVO from(User user) {
        return new UserVO(
                user.getId(),
                user.getStudentNo(),
                user.getNickname(),
                user.getAvatar(),
                user.getPhone(),
                user.getEmail(),
                user.getCampus(),
                user.getCollege(),
                user.getCertStatus(),
                user.getRole(),
                user.getStatus(),
                user.getCreatedAt()
        );
    }
}
