package com.campus.trade.common.result;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ResultTest {

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void okShouldCarrySuccessCodeAndTraceId() {
        MDC.put("traceId", "abc12345");

        Result<String> result = Result.ok("data");

        assertEquals(0, result.getCode());
        assertEquals("ok", result.getMessage());
        assertEquals("data", result.getData());
        assertEquals("abc12345", result.getTraceId());
    }

    @Test
    void failShouldMapKnownErrorCode() {
        Result<Void> result = Result.fail(ErrorCode.ITEM_LOCKED);

        assertEquals(30003, result.getCode());
        assertEquals("该商品已被他人下单", result.getMessage());
        assertNull(result.getData());
    }

    @Test
    void failShouldAllowCustomMessage() {
        Result<Void> result = Result.fail(ErrorCode.ORDER_STATUS_INVALID, "订单已是待付款状态");

        assertEquals(40002, result.getCode());
        assertEquals("订单已是待付款状态", result.getMessage());
    }
}
