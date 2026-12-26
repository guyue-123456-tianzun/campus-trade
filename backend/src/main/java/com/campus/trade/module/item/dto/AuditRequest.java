package com.campus.trade.module.item.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 后台商品审核：通过 / 驳回。
 */
public record AuditRequest(
        @NotNull(message = "审核结果不能为空")
        Boolean approved
) {
}
