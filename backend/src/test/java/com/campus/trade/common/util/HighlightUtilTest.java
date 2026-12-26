package com.campus.trade.common.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HighlightUtilTest {

    @Test
    void shouldFindSingleChineseRange() {
        List<HighlightUtil.Range> ranges = HighlightUtil.findRanges("高等数学 第七版 上册", List.of("数学"));
        assertEquals(1, ranges.size());
        assertEquals(new HighlightUtil.Range(2, 4), ranges.get(0));
    }

    @Test
    void synonymTermShouldHighlightFullWord() {
        // 搜「高数」时 terms = [高数, 高等数学]；正文里只有「高等数学」整体命中
        List<HighlightUtil.Range> ranges = HighlightUtil.findRanges("高等数学 第七版", List.of("高数", "高等数学"));
        assertEquals(1, ranges.size());
        assertEquals(new HighlightUtil.Range(0, 4), ranges.get(0));
    }

    @Test
    void shouldMergeOverlappingAndHandleMultiple() {
        List<HighlightUtil.Range> merged = HighlightUtil.findRanges("abcd", List.of("ab", "bc"));
        assertEquals(1, merged.size());
        assertEquals(new HighlightUtil.Range(0, 3), merged.get(0));

        List<HighlightUtil.Range> multiple = HighlightUtil.findRanges("hello World hello", List.of("hello"));
        assertEquals(2, multiple.size());
        assertEquals(new HighlightUtil.Range(0, 5), multiple.get(0));
        assertEquals(new HighlightUtil.Range(12, 17), multiple.get(1));
    }

    @Test
    void noTermShouldReturnEmpty() {
        assertTrue(HighlightUtil.findRanges("高等数学", List.of()).isEmpty());
        assertTrue(HighlightUtil.findRanges("", List.of("数学")).isEmpty());
    }

    @Test
    void snippetShouldCenterAroundFirstHit() {
        String desc = "这是一段很长的描述文字".repeat(10) + "包含概率论重点" + "后面还有很多内容".repeat(10);
        String snippet = HighlightUtil.snippet(desc, List.of("概率论"), 60);
        assertEquals(60, snippet.length());
        assertTrue(snippet.contains("概率论"));
    }

    @Test
    void shortTextShouldReturnAsIs() {
        assertEquals("短文本", HighlightUtil.snippet("短文本", List.of("文本"), 100));
    }
}
