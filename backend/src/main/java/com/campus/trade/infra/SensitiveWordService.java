package com.campus.trade.infra;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 敏感词过滤：自研 DFA / Trie（spec 07 §2.1、§16.2）。
 * 构建一次常驻内存，扫描近似 O(n × 最大词长)；
 * 词库 resources/sensitive-words.txt（一行一个词，# 开头为注释）。
 */
@Slf4j
@Component
public class SensitiveWordService {

    private static final String DICT_PATH = "sensitive-words.txt";

    private static class Node {
        final Map<Character, Node> next = new HashMap<>();
        boolean end;
    }

    private final Node root = new Node();

    @PostConstruct
    public void load() {
        ClassPathResource resource = new ClassPathResource(DICT_PATH);
        if (!resource.exists()) {
            log.warn("敏感词词库 {} 不存在，敏感词过滤为空", DICT_PATH);
            return;
        }
        int count = 0;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String word = line.trim();
                if (word.isEmpty() || word.startsWith("#")) {
                    continue;
                }
                addWord(word);
                count++;
            }
        } catch (Exception e) {
            log.error("加载敏感词词库失败", e);
        }
        log.info("敏感词词库加载完成，共 {} 条", count);
    }

    private void addWord(String word) {
        Node node = root;
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            node = node.next.computeIfAbsent(c, k -> new Node());
        }
        node.end = true;
    }

    /**
     * 返回文本中命中的全部敏感词（去重）。
     */
    public Set<String> findAll(String text) {
        Set<String> hits = new LinkedHashSet<>();
        if (text == null || text.isEmpty()) {
            return hits;
        }
        for (int start = 0; start < text.length(); start++) {
            Node node = root;
            for (int i = start; i < text.length(); i++) {
                node = node.next.get(text.charAt(i));
                if (node == null) {
                    break;
                }
                if (node.end) {
                    hits.add(text.substring(start, i + 1));
                }
            }
        }
        return hits;
    }

    public boolean contains(String text) {
        return !findAll(text).isEmpty();
    }

    /**
     * 将命中的敏感词每个字符替换为 '*'（用于聊天/评价等不阻断场景）。
     */
    public String replace(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        char[] chars = text.toCharArray();
        for (int start = 0; start < chars.length; start++) {
            Node node = root;
            int end = -1;
            for (int i = start; i < chars.length; i++) {
                node = node.next.get(chars[i]);
                if (node == null) {
                    break;
                }
                if (node.end) {
                    end = i;
                }
            }
            if (end >= 0) {
                for (int i = start; i <= end; i++) {
                    chars[i] = '*';
                }
            }
        }
        return new String(chars);
    }
}
