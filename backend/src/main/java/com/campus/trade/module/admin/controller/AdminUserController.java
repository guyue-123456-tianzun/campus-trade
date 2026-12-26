package com.campus.trade.module.admin.controller;

import com.campus.trade.common.result.PageResult;
import com.campus.trade.common.result.Result;
import com.campus.trade.module.admin.dto.AdminUserVO;
import com.campus.trade.module.admin.dto.UserStatusRequest;
import com.campus.trade.module.admin.service.AdminUserService;
import com.campus.trade.security.RequireRole;
import com.campus.trade.security.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理后台 · 用户（T5.3）。
 */
@Tag(name = "管理后台-用户")
@RestController
@RequestMapping("/api/admin/users")
@RequireRole(1)
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;

    @Operation(summary = "用户列表（按学号/昵称搜索、按状态筛选）")
    @GetMapping
    public Result<PageResult<AdminUserVO>> list(@RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) Integer status,
                                                @RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size) {
        return Result.ok(adminUserService.list(keyword, status, page, size));
    }

    @Operation(summary = "修改用户状态（0 正常 / 1 禁用：踢 WS + 下架在售商品 / 2 限制发布）")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestBody @Valid UserStatusRequest request) {
        adminUserService.updateStatus(UserContext.getUserId(), id, request.status(), request.remark());
        return Result.ok();
    }
}
