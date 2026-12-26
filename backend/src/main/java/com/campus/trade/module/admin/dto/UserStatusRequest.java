package com.campus.trade.module.admin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 修改用户状态：0 正常 / 1 禁用（踢 WS + 下架在售商品）/ 2 限制发布。
 */
public record UserStatusRequest(
        @NotNull(message = "状态不能为空")
        @Min(value = 0, message = "状态不合法")
        @Max(value = 2, message = "状态不合法")
        Integer status,

        @Size(max = 200, message = "备注最多 200 字")
        String remark
) {
}
