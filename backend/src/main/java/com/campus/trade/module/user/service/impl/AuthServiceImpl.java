package com.campus.trade.module.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.trade.common.exception.BizException;
import com.campus.trade.common.result.ErrorCode;
import com.campus.trade.common.util.JwtUtil;
import com.campus.trade.infra.SensitiveWordService;
import com.campus.trade.module.user.dto.LoginRequest;
import com.campus.trade.module.user.dto.LoginResponse;
import com.campus.trade.module.user.dto.RegisterRequest;
import com.campus.trade.module.user.dto.UserVO;
import com.campus.trade.module.user.entity.User;
import com.campus.trade.module.user.entity.Wallet;
import com.campus.trade.module.user.mapper.UserMapper;
import com.campus.trade.module.user.mapper.WalletMapper;
import com.campus.trade.module.user.service.AuthService;
import com.campus.trade.security.AuthInterceptor;
import com.campus.trade.security.LoginUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final Duration FAIL_WINDOW = Duration.ofMinutes(15);
    private static final int MAX_FAIL = 5;
    private static final Duration STATUS_TTL = Duration.ofMinutes(5);

    private final UserMapper userMapper;
    private final WalletMapper walletMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redis;
    private final SensitiveWordService sensitiveWordService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO register(RegisterRequest req) {
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getStudentNo, req.studentNo()));
        if (exists != null && exists > 0) {
            throw new BizException(ErrorCode.STUDENT_NO_EXISTS);
        }
        User user = new User();
        user.setStudentNo(req.studentNo());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        String nickname = req.nickname() == null ? "" : req.nickname().trim();
        if (nickname.isEmpty()) {
            String no = req.studentNo();
            nickname = "同学" + no.substring(Math.max(0, no.length() - 4));
        }
        if (sensitiveWordService.contains(nickname)) {
            throw new BizException(ErrorCode.SENSITIVE_WORD, "昵称包含敏感词");
        }
        user.setNickname(nickname);
        user.setCampus(trimToNull(req.campus()));
        user.setCollege(trimToNull(req.college()));
        user.setPhone(trimToNull(req.phone()));
        user.setEmail(trimToNull(req.email()));
        user.setCertStatus(0);
        user.setRole(0);
        user.setStatus(0);
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            throw new BizException(ErrorCode.STUDENT_NO_EXISTS);
        }
        // 每个用户创建即拥有钱包（余额 0）
        Wallet wallet = new Wallet();
        wallet.setUserId(user.getId());
        wallet.setBalance(BigDecimal.ZERO);
        wallet.setVersion(0);
        walletMapper.insert(wallet);
        return UserVO.from(userMapper.selectById(user.getId()));
    }

    @Override
    public LoginResponse login(LoginRequest req) {
        String studentNo = req.studentNo().trim();
        if (isLoginLocked(studentNo)) {
            throw new BizException(ErrorCode.TOO_MANY_REQUESTS, "登录失败次数过多，请 15 分钟后再试");
        }
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getStudentNo, studentNo));
        if (user == null || !passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            int fails = recordLoginFailure(studentNo);
            if (fails >= MAX_FAIL) {
                throw new BizException(ErrorCode.TOO_MANY_REQUESTS, "登录失败次数过多，请 15 分钟后再试");
            }
            throw new BizException(ErrorCode.LOGIN_FAILED);
        }
        if (user.getStatus() != null && user.getStatus() == 1) {
            throw new BizException(ErrorCode.ACCOUNT_DISABLED);
        }
        clearLoginFailure(studentNo);
        String token = jwtUtil.generate(user.getId(), user.getRole() == null ? 0 : user.getRole(), user.getStudentNo());

        User update = new User();
        update.setId(user.getId());
        update.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(update);

        cacheUserStatus(user.getId(), user.getStatus());
        return new LoginResponse(token, UserVO.from(user));
    }

    @Override
    public void logout(LoginUser loginUser) {
        if (loginUser == null || loginUser.getJti() == null) {
            return;
        }
        long ttl = loginUser.getExpiresAt() - System.currentTimeMillis();
        if (ttl <= 0) {
            return;
        }
        redis.opsForValue().set(AuthInterceptor.BLACKLIST_KEY_PREFIX + loginUser.getJti(), "1", Duration.ofMillis(ttl));
    }

    // ---------- 登录失败锁定（同学号连续失败 5 次锁 15 分钟；Redis 不可用时降级放行） ----------

    private boolean isLoginLocked(String studentNo) {
        try {
            return Boolean.TRUE.equals(redis.hasKey("login:lock:" + studentNo));
        } catch (Exception e) {
            log.warn("Redis 不可用，跳过登录锁定校验: {}", e.getMessage());
            return false;
        }
    }

    private int recordLoginFailure(String studentNo) {
        try {
            String failKey = "login:fail:" + studentNo;
            Long count = redis.opsForValue().increment(failKey);
            if (count != null && count == 1) {
                redis.expire(failKey, FAIL_WINDOW);
            }
            if (count != null && count >= MAX_FAIL) {
                redis.opsForValue().set("login:lock:" + studentNo, "1", FAIL_WINDOW);
                redis.delete(failKey);
            }
            return count == null ? 0 : count.intValue();
        } catch (Exception e) {
            log.warn("Redis 不可用，跳过登录失败计数: {}", e.getMessage());
            return 0;
        }
    }

    private void clearLoginFailure(String studentNo) {
        try {
            redis.delete("login:fail:" + studentNo);
            redis.delete("login:lock:" + studentNo);
        } catch (Exception e) {
            log.warn("Redis 不可用，跳过清理登录失败计数: {}", e.getMessage());
        }
    }

    private void cacheUserStatus(Long userId, Integer status) {
        try {
            redis.opsForValue().set(AuthInterceptor.USER_STATUS_KEY_PREFIX + userId,
                    String.valueOf(status == null ? 0 : status), STATUS_TTL);
        } catch (Exception e) {
            log.warn("Redis 不可用，跳过 user:status 缓存: {}", e.getMessage());
        }
    }

    private static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String trimmed = s.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
