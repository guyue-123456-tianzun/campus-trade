package com.campus.trade.module.order.dto;

import jakarta.validation.constraints.NotNull;

public record OrderCreateRequest(
        @NotNull(message = "商品不能为空")
        Long itemId
) {
}
