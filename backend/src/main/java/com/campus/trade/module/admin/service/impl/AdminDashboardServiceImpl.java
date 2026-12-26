package com.campus.trade.module.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.trade.module.admin.dto.DashboardVO;
import com.campus.trade.module.admin.service.AdminDashboardService;
import com.campus.trade.module.item.entity.Item;
import com.campus.trade.module.item.mapper.ItemMapper;
import com.campus.trade.module.order.entity.Order;
import com.campus.trade.module.order.entity.Refund;
import com.campus.trade.module.order.mapper.OrderMapper;
import com.campus.trade.module.order.mapper.RefundMapper;
import com.campus.trade.module.social.entity.Report;
import com.campus.trade.module.social.mapper.ReportMapper;
import com.campus.trade.module.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/**
 * 管理看板：基础计数 + 成交额（已完成订单 status=40 的 amount 之和）+ 待处理事项（无 ECharts）。
 */
@Service
@RequiredArgsConstructor
public class AdminDashboardServiceImpl implements AdminDashboardService {

    private final UserMapper userMapper;
    private final ItemMapper itemMapper;
    private final OrderMapper orderMapper;
    private final RefundMapper refundMapper;
    private final ReportMapper reportMapper;

    @Override
    public DashboardVO overview() {
        long userCount = userMapper.selectCount(null);
        long itemCount = itemMapper.selectCount(new LambdaQueryWrapper<Item>().ne(Item::getStatus, 6));
        long onSaleCount = itemMapper.selectCount(new LambdaQueryWrapper<Item>().eq(Item::getStatus, 1));
        long orderCount = orderMapper.selectCount(null);
        BigDecimal gmv = orderMapper.sumFinishedAmount();
        if (gmv == null) {
            gmv = BigDecimal.ZERO;
        }
        gmv = gmv.setScale(2, RoundingMode.HALF_UP);
        long todayOrderCount = orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                .ge(Order::getCreatedAt, LocalDate.now().atStartOfDay()));
        long pendingAuditCount = itemMapper.selectCount(new LambdaQueryWrapper<Item>().eq(Item::getStatus, 0));
        long pendingRefundCount = refundMapper.selectCount(new LambdaQueryWrapper<Refund>().eq(Refund::getStatus, 0));
        long pendingReportCount = reportMapper.selectCount(new LambdaQueryWrapper<Report>().eq(Report::getStatus, 0));
        return new DashboardVO(userCount, itemCount, onSaleCount, orderCount, gmv, todayOrderCount,
                pendingAuditCount, pendingRefundCount, pendingReportCount);
    }
}
