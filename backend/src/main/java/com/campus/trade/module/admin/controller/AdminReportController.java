package com.campus.trade.module.admin.controller;

import com.campus.trade.common.result.PageResult;
import com.campus.trade.common.result.Result;
import com.campus.trade.module.social.dto.AdminReportVO;
import com.campus.trade.module.social.dto.ReportHandleRequest;
import com.campus.trade.module.social.service.ReportService;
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
 * 管理后台 · 举报（T5.2）。
 */
@Tag(name = "管理后台-举报")
@RestController
@RequestMapping("/api/admin/reports")
@RequireRole(1)
@RequiredArgsConstructor
public class AdminReportController {

    private final ReportService reportService;

    @Operation(summary = "举报列表（按状态筛选）")
    @GetMapping
    public Result<PageResult<AdminReportVO>> list(@RequestParam(required = false) Integer status,
                                                  @RequestParam(defaultValue = "1") long page,
                                                  @RequestParam(defaultValue = "10") long size) {
        return Result.ok(reportService.adminList(status, page, size));
    }

    @Operation(summary = "处理举报（成立/不成立 + 处理说明）")
    @PutMapping("/{id}/handle")
    public Result<Void> handle(@PathVariable Long id, @RequestBody @Valid ReportHandleRequest request) {
        reportService.adminHandle(id, request.valid(), request.result());
        return Result.ok();
    }
}
