package com.campus.trade.module.user.controller;

import com.campus.trade.common.result.PageResult;
import com.campus.trade.common.result.Result;
import com.campus.trade.module.user.dto.RechargeRequest;
import com.campus.trade.module.user.dto.WalletFlowVO;
import com.campus.trade.module.user.dto.WalletVO;
import com.campus.trade.module.user.service.WalletService;
import com.campus.trade.security.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "钱包")
@RestController
@RequestMapping("/api/users/me/wallet")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    @Operation(summary = "钱包余额")
    @GetMapping
    public Result<WalletVO> wallet() {
        return Result.ok(walletService.getWallet(UserContext.getUserId()));
    }

    @Operation(summary = "资金流水（分页）")
    @GetMapping("/flows")
    public Result<PageResult<WalletFlowVO>> flows(@RequestParam(defaultValue = "1") long page,
                                                  @RequestParam(defaultValue = "10") long size) {
        return Result.ok(walletService.listFlows(UserContext.getUserId(), page, size));
    }

    @Operation(summary = "模拟充值（单笔 0.01~1000.00）")
    @PostMapping("/recharge")
    public Result<WalletVO> recharge(@RequestBody @Valid RechargeRequest request) {
        return Result.ok(walletService.recharge(UserContext.getUserId(), request));
    }
}
