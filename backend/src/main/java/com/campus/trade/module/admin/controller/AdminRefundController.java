package com.campus.trade.module.admin.controller;

import com.campus.trade.common.result.PageResult;
import com.campus.trade.common.result.Result;
import com.campus.trade.module.order.dto.AdminRefundVO;
import com.campus.trade.module.order.dto.ArbitrateRequest;
import com.campus.trade.module.order.service.OrderService;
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
 * 管理后台 · 退款 / 仲裁（spec T3.9）。
 */
@Tag(name = "管理后台-退款仲裁")
@RestController
@RequestMapping("/api/admin/refunds")
@RequireRole(1)
@RequiredArgsConstructor
public class AdminRefundController {

    private final OrderService orderService;

    @Operation(summary = "退款 / 仲裁列表（按状态筛选）")
    @GetMapping
    public Result<PageResult<AdminRefundVO>> page(@RequestParam(required = false) Integer status,
                                                  @RequestParam(defaultValue = "1") long page,
                                                  @RequestParam(defaultValue = "10") long size) {
        return Result.ok(orderService.adminRefunds(status, page, size));
    }

    @Operation(summary = "仲裁（支持买家 70→80；支持卖家按 from_status 回 20 或 30）")
    @PutMapping("/{id}/arbitrate")
    public Result<Void> arbitrate(@PathVariable Long id, @RequestBody @Valid ArbitrateRequest request) {
        orderService.arbitrateRefund(id, request.supportBuyer(), request.remark(), UserContext.getUserId());
        return Result.ok();
    }
}
