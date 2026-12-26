package com.campus.trade.security;

import com.campus.trade.common.exception.BizException;
import com.campus.trade.common.result.ErrorCode;
import com.campus.trade.common.util.JwtUtil;
import com.campus.trade.module.user.entity.User;
import com.campus.trade.module.user.mapper.UserMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;
import java.util.List;

/**
 * 认证 + 授权统一拦截器（spec §6.4 / §12）：
 * 1. 白名单（方法 + 路径显式枚举）：不强制登录，但携带合法 Bearer 时同样解析写入 UserContext（D32）；
 * 2. 非白名单：校验 JWT → 校验登出黑名单 → 校验 user:status（Redis 短缓存，miss 回源 DB，封禁即时生效 D23）→ @RequireRole；
 * 3. afterCompletion 清理 UserContext。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    public static final String USER_STATUS_KEY_PREFIX = "user:status:";
    public static final String BLACKLIST_KEY_PREFIX = "jwt:blacklist:";
    private static final Duration STATUS_CACHE_TTL = Duration.ofMinutes(5);

    /** 白名单：禁止使用 /api/items/** 这类通配（D10）；详情用单段 * 精确到 /api/items/{id} */
    private static final List<String[]> WHITELIST = List.of(
            new String[]{"GET", "/api/ping"},
            new String[]{"POST", "/api/auth/register"},
            new String[]{"POST", "/api/auth/login"},
            new String[]{"GET", "/api/items"},
            new String[]{"GET", "/api/items/*"},
            new String[]{"GET", "/api/items/hot"},
            new String[]{"GET", "/api/items/recommend"},
            new String[]{"GET", "/api/categories/tree"},
            new String[]{"GET", "/api/reviews"}
    );

    private final AntPathMatcher pathMatcher = new AntPathMatcher();
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redis;
    private final UserMapper userMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        String method = request.getMethod();
        String path = request.getRequestURI();
        String token = extractToken(request);

        if (isWhitelisted(method, path)) {
            // 可选鉴权：合法则解析，非法/缺失按游客，不报错
            if (token != null) {
                try {
                    LoginUser guest = jwtUtil.parse(token);
                    if (!isBlacklisted(guest.getJti())) {
                        UserContext.set(guest);
                    }
                } catch (BizException ignored) {
                    // 白名单路径上的非法 token 按游客处理
                }
            }
            return true;
        }

        if (token == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        LoginUser loginUser = jwtUtil.parse(token);
        if (isBlacklisted(loginUser.getJti())) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }

        int status = getUserStatus(loginUser.getUserId());
        if (status == 1) {
            throw new BizException(ErrorCode.ACCOUNT_DISABLED);
        }
        loginUser.setStatus(status);

        // 角色级授权：先校验再写入 UserContext，避免抛异常时 ThreadLocal 残留
        RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (requireRole != null && (loginUser.getRole() == null || loginUser.getRole() != requireRole.value())) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }

        UserContext.set(loginUser);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private boolean isWhitelisted(String method, String path) {
        for (String[] entry : WHITELIST) {
            if (entry[0].equalsIgnoreCase(method) && pathMatcher.match(entry[1], path)) {
                return true;
            }
        }
        return false;
    }

    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            return token.isEmpty() ? null : token;
        }
        return null;
    }

    private boolean isBlacklisted(String jti) {
        if (jti == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(redis.hasKey(BLACKLIST_KEY_PREFIX + jti));
        } catch (Exception e) {
            // 课程演示环境：Redis 不可用时降级放行并告警
            log.warn("Redis 不可用，跳过 JWT 黑名单校验: {}", e.getMessage());
            return false;
        }
    }

    private int getUserStatus(Long userId) {
        String key = USER_STATUS_KEY_PREFIX + userId;
        try {
            String cached = redis.opsForValue().get(key);
            if (cached != null) {
                return Integer.parseInt(cached);
            }
        } catch (Exception e) {
            log.warn("Redis 不可用，user:status 回源 DB: {}", e.getMessage());
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        int status = user.getStatus();
        try {
            redis.opsForValue().set(key, String.valueOf(status), STATUS_CACHE_TTL);
        } catch (Exception ignored) {
            // 缓存写失败不影响业务
        }
        return status;
    }
}
