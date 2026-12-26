package com.campus.trade.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 角色级授权：标注在 Controller 类或方法上，由 AuthInterceptor 在认证通过后校验。
 * 当前角色：0 学生 / 1 管理员。
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {

    int value() default 1;
}
