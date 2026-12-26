package com.campus.trade.task;

import com.campus.trade.module.order.service.OrderTaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 关闭超时未付款订单：每 1 分钟扫描 status=10 且 close_deadline < now()，逐条条件更新（幂等，LIMIT 500）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderTimeoutTask {

    private final OrderTaskService orderTaskService;

    @Scheduled(cron = "0 * * * * ?")
    public void run() {
        try {
            orderTaskService.closeTimeoutOrders();
        } catch (Exception e) {
            log.error("order-timeout 定时任务异常", e);
        }
    }
}
