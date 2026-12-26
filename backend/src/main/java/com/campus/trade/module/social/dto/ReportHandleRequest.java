package com.campus.trade.module.social.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReportHandleRequest(
        @NotNull(message = "处理结果不能为空")
        Boolean valid,

        @Size(max = 200, message = "处理说明最多 200 字")
        String result
) {
}
