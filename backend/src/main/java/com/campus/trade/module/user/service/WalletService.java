package com.campus.trade.module.user.service;

import com.campus.trade.common.result.PageResult;
import com.campus.trade.module.user.dto.RechargeRequest;
import com.campus.trade.module.user.dto.WalletFlowVO;
import com.campus.trade.module.user.dto.WalletVO;

public interface WalletService {

    WalletVO getWallet(Long userId);

    PageResult<WalletFlowVO> listFlows(Long userId, long page, long size);

    WalletVO recharge(Long userId, RechargeRequest request);
}
