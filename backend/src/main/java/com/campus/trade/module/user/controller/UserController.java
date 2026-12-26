package com.campus.trade.module.user.controller;

import com.campus.trade.common.result.Result;
import com.campus.trade.module.user.dto.CertificationCodeRequest;
import com.campus.trade.module.user.dto.CertificationCodeResponse;
import com.campus.trade.module.user.dto.CertificationRequest;
import com.campus.trade.module.user.dto.ChangePasswordRequest;
import com.campus.trade.module.user.dto.UpdateProfileRequest;
import com.campus.trade.module.user.dto.UserVO;
import com.campus.trade.module.user.service.CertificationService;
import com.campus.trade.module.user.service.UserService;
import com.campus.trade.security.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "用户")
@RestController
@RequestMapping("/api/users/me")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final CertificationService certificationService;

    @Operation(summary = "当前用户信息")
    @GetMapping
    public Result<UserVO> me() {
        return Result.ok(userService.getMe(UserContext.getUserId()));
    }

    @Operation(summary = "修改个人资料（昵称/头像/校区/学院/手机）")
    @PutMapping
    public Result<UserVO> update(@RequestBody @Valid UpdateProfileRequest request) {
        return Result.ok(userService.updateProfile(UserContext.getUserId(), request));
    }

    @Operation(summary = "修改密码（需旧密码）")
    @PutMapping("/password")
    public Result<Void> changePassword(@RequestBody @Valid ChangePasswordRequest request) {
        userService.changePassword(UserContext.getUserId(), request);
        return Result.ok();
    }

    @Operation(summary = "发送校园认证验证码（登录态；mock 模式验证码仅回显在本人响应）")
    @PostMapping("/certification/code")
    public Result<CertificationCodeResponse> sendCode(@RequestBody @Valid CertificationCodeRequest request) {
        return Result.ok(certificationService.sendCode(UserContext.getUserId(), request.email()));
    }

    @Operation(summary = "提交校园认证（L1 学号规则 + L2 邮箱验证码）")
    @PostMapping("/certification")
    public Result<UserVO> certify(@RequestBody @Valid CertificationRequest request) {
        return Result.ok(certificationService.certify(UserContext.getUserId(), request));
    }
}
