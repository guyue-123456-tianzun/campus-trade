package com.campus.trade.module.social.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 管理后台举报列表项（含被举报对象摘要与举报人昵称）。
 */
public record AdminReportVO(
        Long id,
        Integer targetType,
        String targetTypeText,
        Long targetId,
        String targetSummary,
        Long reporterId,
        String reporterNickname,
        Integer reason,
        String reasonText,
        String detail,
        List<String> images,
        Integer status,
        String statusText,
        String result,
        LocalDateTime createdAt
) {
}
