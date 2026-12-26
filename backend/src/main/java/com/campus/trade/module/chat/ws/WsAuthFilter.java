package com.campus.trade.module.chat.ws;

import com.campus.trade.common.exception.BizException;
import com.campus.trade.common.result.ErrorCode;
import com.campus.trade.common.result.Result;
import com.campus.trade.common.util.JwtUtil;
import com.campus.trade.module.user.entity.User;
import com.campus.trade.module.user.mapper.UserMapper;
import com.campus.trade.security.AuthInterceptor;
import com.campus.trade.security.LoginUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * WebSocket 握手鉴权（spec §13.1）：
 * 在 HTTP 升级请求进入 Servlet 容器前校验 ?token= —— JWT 合法、未登出、未被封禁，否则直接 401/403 拒绝握手
 * （不是先连上再发「请登录」）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WsAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redis;
    private final UserMapper userMapper;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String token = WsQueryUtil.extractToken(request.getQueryString());
        if (token == null) {
            reject(response, HttpServletResponse.SC_UNAUTHORIZED, ErrorCode.WS_UNAUTHORIZED);
            return;
        }
        LoginUser loginUser;
        try {
            loginUser = jwtUtil.parse(token);
        } catch (BizException e) {
            reject(response, HttpServletResponse.SC_UNAUTHORIZED, ErrorCode.WS_UNAUTHORIZED);
            return;
        }
        if (isBlacklisted(loginUser.getJti())) {
            reject(response, HttpServletResponse.SC_UNAUTHORIZED, ErrorCode.WS_UNAUTHORIZED);
            return;
        }
        User user = userMapper.selectById(loginUser.getUserId());
        if (user == null) {
            reject(response, HttpServletResponse.SC_UNAUTHORIZED, ErrorCode.WS_UNAUTHORIZED);
            return;
        }
        if (user.getStatus() != null && user.getStatus() == 1) {
            reject(response, HttpServletResponse.SC_FORBIDDEN, ErrorCode.ACCOUNT_DISABLED);
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean isBlacklisted(String jti) {
        if (jti == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(redis.hasKey(AuthInterceptor.BLACKLIST_KEY_PREFIX + jti));
        } catch (Exception e) {
            log.warn("Redis 不可用，跳过 WebSocket 握手黑名单校验: {}", e.getMessage());
            return false;
        }
    }

    private void reject(HttpServletResponse response, int httpStatus, ErrorCode code) throws IOException {
        response.setStatus(httpStatus);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(Result.fail(code)));
    }
}
