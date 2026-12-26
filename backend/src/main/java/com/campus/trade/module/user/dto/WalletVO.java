package com.campus.trade.module.user.dto;

import java.math.BigDecimal;

public record WalletVO(Long userId, BigDecimal balance) {
}
