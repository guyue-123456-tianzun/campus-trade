package com.campus.trade.module.user.dto;

/**
 * 认证验证码发送结果。
 * mock 模式（dev/演示默认）下 mockCode 回显在当前登录用户自己的响应中，方便演示；真实 SMTP 下为 null。
 */
public record CertificationCodeResponse(boolean mock, int expireSeconds, String mockCode) {
}
