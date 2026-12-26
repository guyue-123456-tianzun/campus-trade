package com.campus.trade.module.user.controller;

import com.campus.trade.common.result.Result;
import com.campus.trade.module.user.dto.ChangePasswordRequest;
import com.campus.trade.module.user.dto.UpdateProfileRequest;
import com.campus.trade.module.user.dto.UserVO;
import com.campus.trade.module.user.service.UserService;
import com.campus.trade.security.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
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

    @Operation(summary = "当前用户信息")
    @GetMapping
    public Result<UserVO> me() {
        return Result.ok(userService.getMe(UserContext.getUserId()));
    }

    @Operation(summary = "修改个人资料（昵称/手机）")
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

}
