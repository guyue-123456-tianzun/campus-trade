package com.campus.trade.module.order.service;

import com.campus.trade.common.exception.BizException;
import com.campus.trade.module.order.mapper.OrderMapper;
import com.campus.trade.module.order.mapper.RefundMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 定时任务编排（spec §15）：扫描待处理 ID（LIMIT 500 分批），逐条调用单条事务方法；
 * 单条方法本身幂等（条件更新），异常/并发已处理时跳过，不影响其余记录。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderTaskService {

    private final OrderService orderService;
    private final OrderMapper orderMapper;
    private final RefundMapper refundMapper;

    public int closeTimeoutOrders() {
        List<Long> ids = orderMapper.findTimeoutOrderIds();
        int affected = 0;
        for (Long id : ids) {
            try {
                orderService.timeoutCloseOne(id);
                affected++;
            } catch (BizException e) {
                log.info("订单 {} 已被并发处理，跳过超时关闭: {}", id, e.getMessage());
            } catch (Exception e) {
                log.error("超时关闭订单 {} 失败", id, e);
            }
        }
        if (affected > 0) {
            log.info("order-timeout 处理完成，关闭 {} 条", affected);
        }
        return affected;
    }

    public int autoConfirmOrders() {
        List<Long> ids = orderMapper.findAutoConfirmOrderIds();
        int affected = 0;
        for (Long id : ids) {
            try {
                orderService.autoConfirmOne(id);
                affected++;
            } catch (BizException e) {
                log.info("订单 {} 已被并发处理，跳过自动确认: {}", id, e.getMessage());
            } catch (Exception e) {
                log.error("自动确认订单 {} 失败", id, e);
            }
        }
        if (affected > 0) {
            log.info("auto-confirm 处理完成，自动确认 {} 条", affected);
        }
        return affected;
    }

    public int autoAgreeRefunds() {
        List<Long> ids = refundMapper.findAutoAgreeRefundIds();
        int affected = 0;
        for (Long id : ids) {
            try {
                orderService.autoAgreeRefundOne(id);
                affected++;
            } catch (BizException e) {
                log.info("退款单 {} 已被并发处理，跳过自动同意: {}", id, e.getMessage());
            } catch (Exception e) {
                log.error("退款单 {} 自动同意失败", id, e);
            }
        }
        if (affected > 0) {
            log.info("refund-auto-agree 处理完成，自动同意 {} 条", affected);
        }
        return affected;
    }
}
