package com.campus.trade.module.user.controller;

import com.campus.trade.common.result.Result;
import com.campus.trade.module.user.dto.LoginRequest;
import com.campus.trade.module.user.dto.LoginResponse;
import com.campus.trade.module.user.dto.RegisterRequest;
import com.campus.trade.module.user.dto.UserVO;
import com.campus.trade.module.user.service.AuthService;
import com.campus.trade.security.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "认证")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "学号注册")
    @PostMapping("/register")
    public Result<UserVO> register(@RequestBody @Valid RegisterRequest request) {
        return Result.ok(authService.register(request));
    }

    @Operation(summary = "登录，返回 token 与用户信息")
    @PostMapping("/login")
    public Result<LoginResponse> login(@RequestBody @Valid LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    @Operation(summary = "登出（token 加入 Redis 黑名单至过期）")
    @PostMapping("/logout")
    public Result<Void> logout() {
        authService.logout(UserContext.require());
        return Result.ok();
    }
}
