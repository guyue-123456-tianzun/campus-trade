package com.campus.trade.module.order.service;

import com.campus.trade.common.result.PageResult;
import com.campus.trade.module.order.dto.AdminRefundVO;
import com.campus.trade.module.order.dto.OrderCreateRequest;
import com.campus.trade.module.order.dto.OrderDetailVO;
import com.campus.trade.module.order.dto.OrderListVO;
import com.campus.trade.module.order.dto.OrderLogVO;
import com.campus.trade.module.order.dto.RefundApplyRequest;
import com.campus.trade.module.order.dto.RefundRejectRequest;
import com.campus.trade.module.order.dto.RefundVO;

import java.util.List;

public interface OrderService {

    OrderDetailVO create(OrderCreateRequest request);

    OrderDetailVO pay(Long orderId);

    OrderDetailVO generatePickupCode(Long orderId);

    OrderDetailVO verify(Long orderId, String code);

    OrderDetailVO confirm(Long orderId);

    OrderDetailVO cancel(Long orderId);

    RefundVO applyRefund(Long orderId, RefundApplyRequest request);

    void agreeRefund(Long orderId);

    void rejectRefund(Long orderId, RefundRejectRequest request);

    OrderDetailVO detail(Long orderId);

    PageResult<OrderListVO> listOrders(Long userId, boolean asBuyer, Integer status, long page, long size);

    List<OrderLogVO> logs(Long orderId);

    // ---------- 管理后台 ----------

    void arbitrateRefund(Long refundId, boolean supportBuyer, String remark, Long adminId);

    PageResult<AdminRefundVO> adminRefunds(Integer status, long page, long size);

    // ---------- 定时任务单条事务方法（由 OrderTaskService 循环调用） ----------

    void timeoutCloseOne(Long orderId);

    void autoConfirmOne(Long orderId);

    void autoAgreeRefundOne(Long refundId);
}
