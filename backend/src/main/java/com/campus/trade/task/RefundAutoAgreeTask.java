package com.campus.trade.task;

import com.campus.trade.module.order.service.OrderTaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 退款 48 小时超时自动同意：每 10 分钟扫描待处理退款（status=0 且 active_flag=1 且创建超 48h）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RefundAutoAgreeTask {

    private final OrderTaskService orderTaskService;

    @Scheduled(cron = "0 */10 * * * ?")
    public void run() {
        try {
            orderTaskService.autoAgreeRefunds();
        } catch (Exception e) {
            log.error("refund-auto-agree 定时任务异常", e);
        }
    }
}
