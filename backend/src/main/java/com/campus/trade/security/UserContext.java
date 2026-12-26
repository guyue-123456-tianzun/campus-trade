package com.campus.trade.security;

import com.campus.trade.common.exception.BizException;
import com.campus.trade.common.result.ErrorCode;

/**
 * ThreadLocal 持有当前请求的 LoginUser。
 * 约定：AuthInterceptor 在 afterCompletion 中必须 clear()，否则 Tomcat 线程复用会「串号」。
 */
public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static LoginUser require() {
        LoginUser user = HOLDER.get();
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return user;
    }

    public static Long getUserId() {
        return require().getUserId();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
