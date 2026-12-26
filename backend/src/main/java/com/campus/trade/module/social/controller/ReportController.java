package com.campus.trade.module.social.controller;

import com.campus.trade.common.result.Result;
import com.campus.trade.module.social.dto.ReportCreateRequest;
import com.campus.trade.module.social.dto.ReportVO;
import com.campus.trade.module.social.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "举报")
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @Operation(summary = "举报商品/用户/评价（同一内容每人一次；商品累计 3 个不同用户举报自动下架）")
    @PostMapping
    public Result<ReportVO> create(@RequestBody @Valid ReportCreateRequest request) {
        return Result.ok(reportService.create(request));
    }
}
