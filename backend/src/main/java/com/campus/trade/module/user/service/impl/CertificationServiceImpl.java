package com.campus.trade.module.user.service.impl;

import com.campus.trade.common.exception.BizException;
import com.campus.trade.common.result.ErrorCode;
import com.campus.trade.infra.MailService;
import com.campus.trade.module.user.dto.CertificationCodeResponse;
import com.campus.trade.module.user.dto.CertificationRequest;
import com.campus.trade.module.user.dto.UserVO;
import com.campus.trade.module.user.entity.User;
import com.campus.trade.module.user.entity.UserCertification;
import com.campus.trade.module.user.mapper.UserCertificationMapper;
import com.campus.trade.module.user.mapper.UserMapper;
import com.campus.trade.module.user.service.CertificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 校园认证（spec D6 / D15 / D22）：
 * L1 学号规则（7-12 位数字，兼容演示账号）+ L2 校园邮箱验证码（@xxx.edu.cn）；
 * 验证码接口必须登录（与当前 userId + 邮箱绑定）；mock 模式验证码仅回显在本人响应与日志中。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CertificationServiceImpl implements CertificationService {

    private static final String CODE_KEY = "cert:code:";
    private static final String INTERVAL_KEY = "cert:code:interval:";
    private static final String DAILY_KEY = "cert:code:daily:";
    private static final Duration CODE_TTL = Duration.ofMinutes(5);
    private static final Duration SEND_INTERVAL = Duration.ofSeconds(60);
    private static final int DAILY_MAX = 10;

    private static final Pattern CAMPUS_EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.edu\\.cn$");
    private static final Pattern STUDENT_NO_RULE = Pattern.compile("^\\d{7,12}$");

    private final UserMapper userMapper;
    private final UserCertificationMapper certificationMapper;
    private final StringRedisTemplate redis;
    private final MailService mailService;
    private final SecureRandom random = new SecureRandom();

    @Override
    public CertificationCodeResponse sendCode(Long userId, String email) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (!CAMPUS_EMAIL.matcher(normalizedEmail).matches()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请使用校园邮箱（@xxx.edu.cn）");
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        if (user.getCertStatus() != null && user.getCertStatus() == 2) {
            throw new BizException(ErrorCode.PARAM_INVALID, "已完成校园认证，无需重复认证");
        }
        Boolean first = redis.opsForValue().setIfAbsent(INTERVAL_KEY + userId, "1", SEND_INTERVAL);
        if (!Boolean.TRUE.equals(first)) {
            throw new BizException(ErrorCode.TOO_MANY_REQUESTS, "验证码发送过于频繁，请 60 秒后再试");
        }
        Long daily = redis.opsForValue().increment(DAILY_KEY + userId);
        if (daily != null && daily == 1) {
            redis.expire(DAILY_KEY + userId, Duration.ofHours(24));
        }
        if (daily != null && daily > DAILY_MAX) {
            throw new BizException(ErrorCode.TOO_MANY_REQUESTS, "今日验证码发送次数已达上限");
        }

        String code = String.format("%06d", random.nextInt(1_000_000));
        redis.opsForValue().set(CODE_KEY + userId, normalizedEmail + "|" + code, CODE_TTL);
        mailService.sendCertificationCode(normalizedEmail, code);
        log.info("认证验证码已生成 userId={} email={} mock={}", userId, maskEmail(normalizedEmail), mailService.isMock());
        return new CertificationCodeResponse(mailService.isMock(), (int) CODE_TTL.toSeconds(), mailService.isMock() ? code : null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO certify(Long userId, CertificationRequest req) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        if (user.getCertStatus() != null && user.getCertStatus() == 2) {
            return UserVO.from(user);
        }
        if (!STUDENT_NO_RULE.matcher(user.getStudentNo()).matches()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "学号不符合校园认证规则（需 7-12 位数字），请联系管理员");
        }
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        String stored = redis.opsForValue().get(CODE_KEY + userId);
        if (stored == null) {
            throw new BizException(ErrorCode.VERIFY_CODE_INVALID);
        }
        int idx = stored.lastIndexOf('|');
        String storedEmail = stored.substring(0, idx);
        String storedCode = stored.substring(idx + 1);
        if (!storedEmail.equals(email) || !storedCode.equals(req.code().trim())) {
            throw new BizException(ErrorCode.VERIFY_CODE_INVALID);
        }

        User update = new User();
        update.setId(userId);
        update.setCertStatus(2);
        update.setEmail(email);
        userMapper.updateById(update);

        UserCertification record = new UserCertification();
        record.setUserId(userId);
        record.setStudentNo(user.getStudentNo());
        record.setEmail(email);
        record.setStatus(1);
        record.setSubmitAt(LocalDateTime.now());
        record.setAuditAt(LocalDateTime.now());
        record.setRemark("L1 学号规则 + L2 校园邮箱验证码通过");
        certificationMapper.insert(record);

        redis.delete(CODE_KEY + userId);
        redis.delete(INTERVAL_KEY + userId);
        return UserVO.from(userMapper.selectById(userId));
    }

    private static String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 0) {
            return "***";
        }
        String name = email.substring(0, at);
        String visible = name.length() <= 2 ? name.substring(0, 1) : name.substring(0, 2);
        return visible + "***" + email.substring(at);
    }
}
