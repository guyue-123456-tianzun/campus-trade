package com.campus.trade.module.order.controller;

import com.campus.trade.common.result.PageResult;
import com.campus.trade.common.result.Result;
import com.campus.trade.module.order.dto.OrderCreateRequest;
import com.campus.trade.module.order.dto.OrderDetailVO;
import com.campus.trade.module.order.dto.OrderListVO;
import com.campus.trade.module.order.dto.OrderLogVO;
import com.campus.trade.module.order.dto.RefundApplyRequest;
import com.campus.trade.module.order.dto.RefundRejectRequest;
import com.campus.trade.module.order.dto.RefundVO;
import com.campus.trade.module.order.dto.VerifyPickupCodeRequest;
import com.campus.trade.module.order.service.OrderService;
import com.campus.trade.security.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "订单")
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @Operation(summary = "创建订单（锁货；≤3 笔待付款；10 次/分钟）")
    @PostMapping
    public Result<OrderDetailVO> create(@RequestBody @Valid OrderCreateRequest request) {
        return Result.ok(orderService.create(request));
    }

    @Operation(summary = "我买到的（按状态筛选）")
    @GetMapping("/bought")
    public Result<PageResult<OrderListVO>> bought(@RequestParam(required = false) Integer status,
                                                  @RequestParam(defaultValue = "1") long page,
                                                  @RequestParam(defaultValue = "10") long size) {
        return Result.ok(orderService.listOrders(UserContext.getUserId(), true, status, page, size));
    }

    @Operation(summary = "我卖出的（按状态筛选）")
    @GetMapping("/sold")
    public Result<PageResult<OrderListVO>> sold(@RequestParam(required = false) Integer status,
                                                @RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size) {
        return Result.ok(orderService.listOrders(UserContext.getUserId(), false, status, page, size));
    }

    @Operation(summary = "订单详情（参与方；含 allowedActions / pickupCodeReady；pickupCode 仅卖家在待交付时可见）")
    @GetMapping("/{id}")
    public Result<OrderDetailVO> detail(@PathVariable Long id) {
        return Result.ok(orderService.detail(id));
    }

    @Operation(summary = "支付（余额条件扣款 + 资金托管；重复支付幂等返回成功）")
    @PostMapping("/{id}/pay")
    public Result<OrderDetailVO> pay(@PathVariable Long id) {
        return Result.ok(orderService.pay(id));
    }

    @Operation(summary = "卖家生成取货码（幂等返回原码；每单每分钟 3 次）")
    @PostMapping("/{id}/pickup-code")
    public Result<OrderDetailVO> pickupCode(@PathVariable Long id) {
        return Result.ok(orderService.generatePickupCode(id));
    }

    @Operation(summary = "买家核验取货码（错 5 次锁 10 分钟）")
    @PostMapping("/{id}/verify")
    public Result<OrderDetailVO> verify(@PathVariable Long id, @RequestBody @Valid VerifyPickupCodeRequest request) {
        return Result.ok(orderService.verify(id, request.code()));
    }

    @Operation(summary = "买家确认收货（触发结算）")
    @PostMapping("/{id}/confirm")
    public Result<OrderDetailVO> confirm(@PathVariable Long id) {
        return Result.ok(orderService.confirm(id));
    }

    @Operation(summary = "买家取消订单（仅待付款）")
    @PostMapping("/{id}/cancel")
    public Result<OrderDetailVO> cancel(@PathVariable Long id) {
        return Result.ok(orderService.cancel(id));
    }

    @Operation(summary = "买家申请退款（20/30 → 60；同单仅一个进行中退款）")
    @PostMapping("/{id}/refund")
    public Result<RefundVO> applyRefund(@PathVariable Long id, @RequestBody @Valid RefundApplyRequest request) {
        return Result.ok(orderService.applyRefund(id, request));
    }

    @Operation(summary = "卖家同意退款（60 → 80；按 from_status 处置商品）")
    @PostMapping("/{id}/refund/agree")
    public Result<Void> agreeRefund(@PathVariable Long id) {
        orderService.agreeRefund(id);
        return Result.ok();
    }

    @Operation(summary = "卖家拒绝退款（60 → 70 进入仲裁）")
    @PostMapping("/{id}/refund/reject")
    public Result<Void> rejectRefund(@PathVariable Long id, @RequestBody @Valid RefundRejectRequest request) {
        orderService.rejectRefund(id, request);
        return Result.ok();
    }

    @Operation(summary = "状态流转时间轴（参与方）")
    @GetMapping("/{id}/logs")
    public Result<List<OrderLogVO>> logs(@PathVariable Long id) {
        return Result.ok(orderService.logs(id));
    }
}
