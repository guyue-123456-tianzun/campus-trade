package com.campus.trade.task;

import com.campus.trade.module.order.service.OrderTaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 自动确认收货：每小时扫描 status=30 且 deliver_time + 24h < now()，逐条条件更新并结算（D5/D20）。
 * 仲裁回到 30 时 deliver_time 已重置为裁决时间，因此不会立即触发。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AutoConfirmTask {

    private final OrderTaskService orderTaskService;

    @Scheduled(cron = "0 0 * * * ?")
    public void run() {
        try {
            orderTaskService.autoConfirmOrders();
        } catch (Exception e) {
            log.error("auto-confirm 定时任务异常", e);
        }
    }
}
