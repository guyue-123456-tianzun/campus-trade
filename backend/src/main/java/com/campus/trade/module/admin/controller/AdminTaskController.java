package com.campus.trade.module.admin.controller;

import com.campus.trade.common.exception.BizException;
import com.campus.trade.common.result.ErrorCode;
import com.campus.trade.common.result.Result;
import com.campus.trade.module.order.service.OrderTaskService;
import com.campus.trade.security.RequireRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 管理后台 · 定时任务手动触发（演示时不用等 30 分钟；spec §15）。
 * 已支持：order-timeout / auto-confirm / refund-auto-agree；hot-rank / itemcf 在 T6 接入。
 */
@Tag(name = "管理后台-任务")
@RestController
@RequestMapping("/api/admin/task")
@RequireRole(1)
@RequiredArgsConstructor
public class AdminTaskController {

    private final OrderTaskService orderTaskService;

    @Operation(summary = "手动触发定时任务（order-timeout / auto-confirm / refund-auto-agree）")
    @PostMapping("/{name}/run")
    public Result<Map<String, Object>> run(@PathVariable String name) {
        int affected = switch (name) {
            case "order-timeout" -> orderTaskService.closeTimeoutOrders();
            case "auto-confirm" -> orderTaskService.autoConfirmOrders();
            case "refund-auto-agree" -> orderTaskService.autoAgreeRefunds();
            default -> throw new BizException(ErrorCode.PARAM_INVALID, "未知任务：" + name);
        };
        return Result.ok(Map.of("task", name, "affected", affected));
    }
}
