package com.campus.trade.module.item.dto;

import jakarta.validation.constraints.Size;

public record AdminOffShelfRequest(
        @Size(max = 200, message = "处理说明最多 200 字")
        String remark
) {
}
