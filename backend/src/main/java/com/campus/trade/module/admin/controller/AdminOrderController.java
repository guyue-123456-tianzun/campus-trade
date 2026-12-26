package com.campus.trade.module.admin.controller;

import com.campus.trade.common.result.PageResult;
import com.campus.trade.common.result.Result;
import com.campus.trade.module.admin.dto.AdminOrderMessagesVO;
import com.campus.trade.module.admin.dto.AdminOrderVO;
import com.campus.trade.module.admin.service.AdminOrderService;
import com.campus.trade.security.RequireRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理后台 · 订单（T5.3）与仲裁聊天取证（T5.4，D27）。
 */
@Tag(name = "管理后台-订单")
@RestController
@RequestMapping("/api/admin/orders")
@RequireRole(1)
@RequiredArgsConstructor
public class AdminOrderController {

    private final AdminOrderService adminOrderService;

    @Operation(summary = "订单列表（按状态筛选、按订单号/商品标题搜索）")
    @GetMapping
    public Result<PageResult<AdminOrderVO>> list(@RequestParam(required = false) Integer status,
                                                 @RequestParam(required = false) String keyword,
                                                 @RequestParam(defaultValue = "1") long page,
                                                 @RequestParam(defaultValue = "10") long size) {
        return Result.ok(adminOrderService.list(status, keyword, page, size));
    }

    @Operation(summary = "仲裁聊天取证（只读；仅该订单 buyer↔seller 关于该 item 的唯一会话）")
    @GetMapping("/{orderId}/messages")
    public Result<AdminOrderMessagesVO> messages(@PathVariable Long orderId,
                                                 @RequestParam(required = false) Long lastId,
                                                 @RequestParam(defaultValue = "20") Integer size) {
        return Result.ok(adminOrderService.orderMessages(orderId, lastId, size));
    }
}
