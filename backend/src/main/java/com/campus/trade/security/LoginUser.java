package com.campus.trade.security;

import lombok.Data;

/**
 * 当前登录用户上下文对象：由 AuthInterceptor 从 JWT + user:status 构造。
 */
@Data
public class LoginUser {

    private Long userId;
    private String studentNo;
    private Integer role;
    /** JWT 的 jti，用于登出黑名单 */
    private String jti;
    /** JWT 过期时间（epoch millis），用于黑名单 TTL */
    private long expiresAt;
    /** 实时用户状态（0 正常 / 1 禁用 / 2 限制发布） */
    private Integer status;

    public boolean isAdmin() {
        return role != null && role == 1;
    }
}
