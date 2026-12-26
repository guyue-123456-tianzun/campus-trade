package com.campus.trade.module.item.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * 发布 / 编辑商品入参（PUT 为全量更新）。
 * 图片数量上限（≤9）在 Service 中校验，超出返回 30006；每张图必须是 /files/ 开头。
 */
public record ItemSaveRequest(
        @NotNull(message = "分类不能为空")
        Long categoryId,

        @NotBlank(message = "标题不能为空")
        @Size(max = 60, message = "标题最多 60 字")
        String title,

        @Size(max = 2000, message = "描述最多 2000 字")
        String description,

        @NotNull(message = "价格不能为空")
        @DecimalMin(value = "0.01", message = "价格至少 0.01")
        @Digits(integer = 8, fraction = 2, message = "价格最多两位小数")
        BigDecimal price,

        @DecimalMin(value = "0.00", message = "原价不能为负")
        @Digits(integer = 8, fraction = 2, message = "原价最多两位小数")
        BigDecimal originalPrice,

        @NotNull(message = "成色不能为空")
        @Min(value = 1, message = "成色需为 1-10")
        @Max(value = 10, message = "成色需为 1-10")
        Integer itemCondition,

        List<String> images
) {
}
