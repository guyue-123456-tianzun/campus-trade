package com.campus.trade.infra;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MailMockGuardTest {

    @Test
    void mockInProdShouldFailStartup() {
        assertThrows(IllegalStateException.class, () -> MailMockGuard.validate(true, true));
    }

    @Test
    void mockInDevIsAllowed() {
        assertDoesNotThrow(() -> MailMockGuard.validate(true, false));
    }

    @Test
    void realSmtpInProdIsAllowed() {
        assertDoesNotThrow(() -> MailMockGuard.validate(false, true));
    }
}
