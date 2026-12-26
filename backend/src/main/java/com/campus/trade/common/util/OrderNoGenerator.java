package com.campus.trade.common.util;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 订单号：yyyyMMddHHmmss(14) + 买家 ID 后 4 位 + 4 位随机数字 = 22 位（spec §7.4）。
 * 唯一索引兜底，冲突时由调用方重试一次。
 */
@Component
public class OrderNoGenerator {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private final SecureRandom random = new SecureRandom();

    public String generate(Long buyerId) {
        String buyerSuffix = String.format("%04d", Math.abs(buyerId == null ? 0 : buyerId) % 10000);
        String rand = String.format("%04d", random.nextInt(10000));
        return LocalDateTime.now().format(FMT) + buyerSuffix + rand;
    }
}
