package com.campus.trade.module.order.service;

import com.campus.trade.common.result.PageResult;
import com.campus.trade.module.order.dto.AdminRefundVO;
import com.campus.trade.module.order.dto.OrderCreateRequest;
import com.campus.trade.module.order.dto.OrderDetailVO;
import com.campus.trade.module.order.dto.OrderListVO;
import com.campus.trade.module.order.dto.RefundApplyRequest;
import com.campus.trade.module.order.dto.RefundVO;

public interface OrderService {

    OrderDetailVO create(OrderCreateRequest request);

    OrderDetailVO pay(Long orderId);

    OrderDetailVO generatePickupCode(Long orderId);

    OrderDetailVO verify(Long orderId, String code);

    OrderDetailVO confirm(Long orderId);

    OrderDetailVO cancel(Long orderId);

    RefundVO applyRefund(Long orderId, RefundApplyRequest request);

    void agreeRefund(Long orderId);

    void rejectRefund(Long orderId);

    OrderDetailVO detail(Long orderId);

    /** 按商品查询当前进行中订单（仅订单参与方可见；无进行中订单返回 null） */
    OrderDetailVO activeByItem(Long itemId);

    PageResult<OrderListVO> listOrders(Long userId, boolean asBuyer, Integer status, long page, long size);

    // ---------- 管理后台 ----------

    void arbitrateRefund(Long refundId, boolean supportBuyer, Long adminId);

    PageResult<AdminRefundVO> adminRefunds(Integer status, long page, long size);
}
