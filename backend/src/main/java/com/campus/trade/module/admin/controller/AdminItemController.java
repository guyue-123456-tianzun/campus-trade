package com.campus.trade.module.admin.controller;

import com.campus.trade.common.result.PageResult;
import com.campus.trade.common.result.Result;
import com.campus.trade.module.item.dto.AdminItemVO;
import com.campus.trade.module.item.dto.AdminOffShelfRequest;
import com.campus.trade.module.item.dto.AuditRequest;
import com.campus.trade.module.item.service.ItemService;
import com.campus.trade.security.RequireRole;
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
 * 管理后台 · 商品（spec T2.9）：全部接口 @RequireRole(ADMIN)。
 */
@Tag(name = "管理后台-商品")
@RestController
@RequestMapping("/api/admin/items")
@RequireRole(1)
@RequiredArgsConstructor
public class AdminItemController {

    private final ItemService itemService;

    @Operation(summary = "商品列表（含待审核；可按状态/标题筛选）")
    @GetMapping
    public Result<PageResult<AdminItemVO>> page(@RequestParam(required = false) Integer status,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size) {
        return Result.ok(itemService.adminPage(status, keyword, page, size));
    }

    @Operation(summary = "商品审核（通过 0→1 / 驳回 0→5 并写审核意见）")
    @PutMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id, @RequestBody @Valid AuditRequest request) {
        itemService.audit(id, request.approved(), request.remark());
        return Result.ok();
    }

    @Operation(summary = "强制下架（→ 已下架 source=2）")
    @PutMapping("/{id}/off-shelf")
    public Result<Void> offShelf(@PathVariable Long id, @RequestBody(required = false) @Valid AdminOffShelfRequest request) {
        itemService.adminOffShelf(id, request == null ? null : request.remark());
        return Result.ok();
    }
}
