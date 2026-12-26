package com.campus.trade.infra;

import com.campus.trade.common.exception.BizException;
import com.campus.trade.common.result.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 验证码邮件：mail.mock=true（dev/演示默认）时不真发，验证码写日志并由调用方在本人响应中回显；
 * prod 环境必须 mail.mock=false 并配置 spring.mail.*（见 MailMockGuard）。
 */
@Slf4j
@Component
public class MailService {

    private final boolean mock;
    private final String from;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    public MailService(@Value("${app.mail.mock:true}") boolean mock,
                       @Value("${spring.mail.username:}") String from,
                       ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.mock = mock;
        this.from = from;
        this.mailSenderProvider = mailSenderProvider;
    }

    public boolean isMock() {
        return mock;
    }

    public void sendCertificationCode(String email, String code) {
        if (mock) {
            log.info("【MOCK 邮件】校园认证验证码 email={} code={}（5 分钟内有效；mail.mock=true 仅用于 dev/演示）", email, code);
            return;
        }
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) {
            throw new BizException(ErrorCode.THIRD_PARTY_ERROR, "邮件服务未配置，无法发送验证码");
        }
        SimpleMailMessage message = new SimpleMailMessage();
        if (StringUtils.hasText(from)) {
            message.setFrom(from);
        }
        message.setTo(email);
        message.setSubject("【校园二手交易】校园认证验证码");
        message.setText("你的校园认证验证码是：" + code + "，5 分钟内有效。若非本人操作请忽略。");
        try {
            sender.send(message);
        } catch (MailException e) {
            log.error("发送验证码邮件失败 email={}", email, e);
            throw new BizException(ErrorCode.THIRD_PARTY_ERROR, "验证码发送失败，请稍后重试");
        }
    }
}
