package com.campus.trade.module.admin.dto;

import java.math.BigDecimal;

/**
 * 管理看板（无 ECharts 图表）：基础计数 + 成交额（status=40 已完成订单金额之和）+ 待处理事项。
 */
public record DashboardVO(
        long userCount,
        long itemCount,
        long onSaleCount,
        long orderCount,
        BigDecimal gmv,
        long todayOrderCount,
        long pendingAuditCount,
        long pendingRefundCount,
        long pendingReportCount
) {
}
