package com.campus.trade.module.social.controller;

import com.campus.trade.common.result.PageResult;
import com.campus.trade.common.result.Result;
import com.campus.trade.module.social.dto.ReviewCreateRequest;
import com.campus.trade.module.social.dto.ReviewVO;
import com.campus.trade.module.social.service.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "评价")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @Operation(summary = "评价对方（订单 40 才可评；同一订单每人一次）")
    @PostMapping("/orders/{orderId}/review")
    public Result<ReviewVO> review(@PathVariable Long orderId, @RequestBody @Valid ReviewCreateRequest request) {
        return Result.ok(reviewService.create(orderId, request));
    }

    @Operation(summary = "某人的评价列表（公开）")
    @GetMapping("/reviews")
    public Result<PageResult<ReviewVO>> list(@RequestParam Long userId,
                                             @RequestParam(defaultValue = "1") long page,
                                             @RequestParam(defaultValue = "10") long size) {
        return Result.ok(reviewService.listByUser(userId, page, size));
    }
}
