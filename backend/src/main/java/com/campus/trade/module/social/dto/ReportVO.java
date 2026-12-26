package com.campus.trade.module.social.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ReportVO(
        Long id,
        Integer targetType,
        Long targetId,
        Integer reason,
        String detail,
        List<String> images,
        Integer status,
        String statusText,
        LocalDateTime createdAt
) {
}
