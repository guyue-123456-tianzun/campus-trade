package com.campus.trade.infra;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * 启动守卫：prod 环境禁止 mail.mock=true（D15 / D22），防止 mock 验证码回显被带上生产。
 */
@Component
public class MailMockGuard {

    public MailMockGuard(@Value("${app.mail.mock:true}") boolean mock, Environment environment) {
        boolean prod = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        validate(mock, prod);
    }

    public static void validate(boolean mock, boolean prod) {
        if (mock && prod) {
            throw new IllegalStateException("禁止在 prod 环境使用 app.mail.mock=true：请配置 MAIL_MOCK=false 与真实 SMTP");
        }
    }
}
