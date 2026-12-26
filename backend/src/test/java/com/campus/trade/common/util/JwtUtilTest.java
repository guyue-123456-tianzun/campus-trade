package com.campus.trade.common.util;

import com.campus.trade.common.exception.BizException;
import com.campus.trade.security.LoginUser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtUtilTest {

    private final JwtUtil jwtUtil = new JwtUtil("unit-test-secret-0123456789-0123456789-abcdef", 7);

    @Test
    void generateAndParseShouldRoundTrip() {
        String token = jwtUtil.generate(1024L, 1, "2021001");

        LoginUser user = jwtUtil.parse(token);

        assertEquals(1024L, user.getUserId());
        assertEquals("2021001", user.getStudentNo());
        assertEquals(1, user.getRole());
        assertNotNull(user.getJti());
        assertEquals(true, user.isAdmin());
        assertEquals(true, user.getExpiresAt() > System.currentTimeMillis());
    }

    @Test
    void tamperedTokenShouldBeUnauthorized() {
        String token = jwtUtil.generate(1L, 0, "2021001");
        String tampered = token.substring(0, token.length() - 2) + "xx";

        BizException ex = assertThrows(BizException.class, () -> jwtUtil.parse(tampered));
        assertEquals(10002, ex.getCode());
    }

    @Test
    void garbageTokenShouldBeUnauthorized() {
        BizException ex = assertThrows(BizException.class, () -> jwtUtil.parse("not-a-jwt"));
        assertEquals(10002, ex.getCode());
    }

    @Test
    void shortSecretShouldFailFast() {
        assertThrows(IllegalStateException.class, () -> new JwtUtil("too-short", 7));
    }
}
