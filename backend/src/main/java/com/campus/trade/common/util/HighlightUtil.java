package com.campus.trade.common.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * 搜索高亮工具（spec D11）：后端只返回纯文本 + 高亮区间 [{start,end}]，
 * 前端用 {{ }} 分段渲染，全程不碰 v-html。
 */
public final class HighlightUtil {

    private HighlightUtil() {
    }

    /** 高亮区间，左闭右开 [start, end) */
    public record Range(int start, int end) {
    }

    /**
     * 在 text 中找出所有命中任一关键词的区间（大小写不敏感），合并重叠/相邻区间后返回。
     */
    public static List<Range> findRanges(String text, Collection<String> terms) {
        if (text == null || text.isEmpty() || terms == null || terms.isEmpty()) {
            return List.of();
        }
        String lower = text.toLowerCase(Locale.ROOT);
        List<int[]> spans = new ArrayList<>();
        for (String term : terms) {
            if (term == null) {
                continue;
            }
            String t = term.trim().toLowerCase(Locale.ROOT);
            if (t.isEmpty()) {
                continue;
            }
            int from = 0;
            while (true) {
                int idx = lower.indexOf(t, from);
                if (idx < 0) {
                    break;
                }
                spans.add(new int[]{idx, idx + t.length()});
                from = idx + 1;
            }
        }
        if (spans.isEmpty()) {
            return List.of();
        }
        spans.sort(Comparator.comparingInt(a -> a[0]));
        List<Range> merged = new ArrayList<>();
        int curStart = spans.get(0)[0];
        int curEnd = spans.get(0)[1];
        for (int i = 1; i < spans.size(); i++) {
            int[] s = spans.get(i);
            if (s[0] <= curEnd) {
                curEnd = Math.max(curEnd, s[1]);
            } else {
                merged.add(new Range(curStart, curEnd));
                curStart = s[0];
                curEnd = s[1];
            }
        }
        merged.add(new Range(curStart, curEnd));
        return merged;
    }

    /**
     * 生成描述摘要：优先围绕首个命中词截取，长度约 maxLen；无命中则从头截取。
     */
    public static String snippet(String text, Collection<String> terms, int maxLen) {
        if (text == null) {
            return "";
        }
        String clean = text.replaceAll("\\s+", " ").trim();
        if (clean.length() <= maxLen) {
            return clean;
        }
        int first = -1;
        if (terms != null) {
            String lower = clean.toLowerCase(Locale.ROOT);
            for (String term : terms) {
                if (term == null) {
                    continue;
                }
                String t = term.trim().toLowerCase(Locale.ROOT);
                if (t.isEmpty()) {
                    continue;
                }
                int idx = lower.indexOf(t);
                if (idx >= 0 && (first < 0 || idx < first)) {
                    first = idx;
                }
            }
        }
        int start = first < 0 ? 0 : Math.max(0, first - 20);
        if (start + maxLen > clean.length()) {
            start = Math.max(0, clean.length() - maxLen);
        }
        return clean.substring(start, start + maxLen);
    }
}
