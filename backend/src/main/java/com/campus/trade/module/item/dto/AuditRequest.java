package com.campus.trade.module.item.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 后台商品审核：通过 / 驳回（驳回必须带意见）。
 */
public record AuditRequest(
        @NotNull(message = "审核结果不能为空")
        Boolean approved,

        @Size(max = 200, message = "审核意见最多 200 字")
        String remark
) {
}
