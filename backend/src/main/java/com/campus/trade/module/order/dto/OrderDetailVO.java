package com.campus.trade.module.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单详情（仅参与方可见）。
 * - pickupCode：仅卖家在 status=20 时返回明文；买家侧永远为 null（D24）
 * - pickupCodeReady：status=20 且卖家已生成取货码（买家据此显示核验输入框）
 * - allowedActions：前端按钮可见性的唯一依据（spec §7.5）
 */
public record OrderDetailVO(
        Long id,
        String orderNo,
        Integer status,
        String statusText,
        Long itemId,
        String itemTitle,
        String itemCover,
        BigDecimal amount,
        Long buyerId,
        Long sellerId,
        String viewerRole,
        String pickupCode,
        boolean pickupCodeReady,
        LocalDateTime closeDeadline,
        LocalDateTime payTime,
        LocalDateTime deliverTime,
        LocalDateTime confirmTime,
        LocalDateTime cancelTime,
        String cancelReason,
        List<String> allowedActions,
        RefundVO refund,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
