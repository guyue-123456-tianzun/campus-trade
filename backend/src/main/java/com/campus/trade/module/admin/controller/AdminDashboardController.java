package com.campus.trade.module.admin.controller;

import com.campus.trade.common.result.Result;
import com.campus.trade.module.admin.dto.DashboardVO;
import com.campus.trade.module.admin.service.AdminDashboardService;
import com.campus.trade.security.RequireRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "管理后台-看板")
@RestController
@RequestMapping("/api/admin/dashboard")
@RequireRole(1)
@RequiredArgsConstructor
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;

    @Operation(summary = "看板统计（用户/商品/订单/成交额/待处理事项；无 ECharts 图表）")
    @GetMapping
    public Result<DashboardVO> overview() {
        return Result.ok(adminDashboardService.overview());
    }
}
