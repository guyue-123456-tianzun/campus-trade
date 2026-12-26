package com.campus.trade.module.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.trade.common.enums.FlowTypeEnum;
import com.campus.trade.common.exception.BizException;
import com.campus.trade.common.result.ErrorCode;
import com.campus.trade.common.result.PageResult;
import com.campus.trade.module.user.dto.RechargeRequest;
import com.campus.trade.module.user.dto.WalletFlowVO;
import com.campus.trade.module.user.dto.WalletVO;
import com.campus.trade.module.user.entity.Wallet;
import com.campus.trade.module.user.entity.WalletFlow;
import com.campus.trade.module.user.mapper.WalletFlowMapper;
import com.campus.trade.module.user.mapper.WalletMapper;
import com.campus.trade.module.user.service.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class WalletServiceImpl implements WalletService {

    private final WalletMapper walletMapper;
    private final WalletFlowMapper walletFlowMapper;

    @Override
    public WalletVO getWallet(Long userId) {
        Wallet wallet = walletMapper.selectOne(new LambdaQueryWrapper<Wallet>().eq(Wallet::getUserId, userId));
        if (wallet == null) {
            throw new BizException(ErrorCode.SYSTEM_BUSY, "钱包不存在");
        }
        return new WalletVO(userId, wallet.getBalance());
    }

    @Override
    public PageResult<WalletFlowVO> listFlows(Long userId, long page, long size) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), 50);
        Page<WalletFlow> result = walletFlowMapper.selectPage(
                new Page<>(safePage, safeSize),
                new LambdaQueryWrapper<WalletFlow>()
                        .eq(WalletFlow::getUserId, userId)
                        .orderByDesc(WalletFlow::getId));
        List<WalletFlowVO> list = result.getRecords().stream()
                .map(f -> new WalletFlowVO(
                        f.getId(), f.getOrderId(), f.getType(), FlowTypeEnum.textOf(f.getType()),
                        f.getAmount(), f.getBalanceAfter(), f.getRemark(), f.getCreatedAt()))
                .toList();
        return PageResult.of(list, result.getTotal(), safePage, safeSize);
    }

    /**
     * 模拟充值：条件 UPDATE 加余额 → SELECT ... FOR UPDATE 当前读新余额 → 写流水（D21）。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public WalletVO recharge(Long userId, RechargeRequest req) {
        BigDecimal amount = req.amount().setScale(2, RoundingMode.HALF_UP);
        int affected = walletMapper.increaseBalance(userId, amount);
        if (affected == 0) {
            throw new BizException(ErrorCode.SYSTEM_BUSY, "钱包不存在");
        }
        BigDecimal newBalance = walletMapper.selectBalanceForUpdate(userId);

        WalletFlow flow = new WalletFlow();
        flow.setUserId(userId);
        flow.setOrderId(null);
        flow.setType(FlowTypeEnum.RECHARGE.getCode());
        flow.setAmount(amount);
        flow.setBalanceAfter(newBalance);
        flow.setRemark("模拟充值");
        walletFlowMapper.insert(flow);

        log.info("充值成功 userId={} amount={} balanceAfter={}", userId, amount, newBalance);
        return new WalletVO(userId, newBalance);
    }
}
