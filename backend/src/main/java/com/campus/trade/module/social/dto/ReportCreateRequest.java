package com.campus.trade.module.social.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 举报：targetType 1 商品 / 2 用户 / 3 评价；reason 1 虚假描述 / 2 违禁品 / 3 价格欺诈 / 4 骚扰 / 5 其他。
 */
public record ReportCreateRequest(
        @NotNull(message = "举报类型不能为空")
        @Min(value = 1, message = "举报类型不合法")
        @Max(value = 3, message = "举报类型不合法")
        Integer targetType,

        @NotNull(message = "举报对象不能为空")
        Long targetId,

        @NotNull(message = "举报理由不能为空")
        @Min(value = 1, message = "举报理由不合法")
        @Max(value = 5, message = "举报理由不合法")
        Integer reason,

        @Size(max = 500, message = "补充说明最多 500 字")
        String detail,

        List<String> images
) {
}
