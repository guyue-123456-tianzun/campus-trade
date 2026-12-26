package com.campus.trade.infra;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SensitiveWordServiceTest {

    private SensitiveWordService service;

    @BeforeEach
    void setUp() {
        service = new SensitiveWordService();
        service.load();
    }

    @Test
    void shouldDetectSensitiveWord() {
        assertTrue(service.contains("低价出售代考服务"));
        assertTrue(service.findAll("代写作业和代写论文都接").containsAll(Set.of("代写作业", "代写论文")));
    }

    @Test
    void normalTextShouldPass() {
        assertFalse(service.contains("高等数学 第七版 上册 有笔记不影响看"));
    }

    @Test
    void replaceShouldMaskEveryChar() {
        assertEquals("**", service.replace("代考"));
        assertEquals("你好**，**", service.replace("你好代考，毒品"));
        assertEquals("没有敏感词", service.replace("没有敏感词"));
    }
}
