package com.campus.trade.module.item.service;

import com.campus.trade.module.item.dto.ItemDetailVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Set;

/**
 * 商品详情缓存（Cache Aside，TTL 10 分钟；spec §16.1）。
 * 编辑 / 下架 / 重新上架 / 删除 / 审核 / 收藏变化时主动删除缓存。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ItemDetailCacheService {

    public static final String KEY_PREFIX = "item:detail:";
    private static final Duration TTL = Duration.ofMinutes(10);

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public ItemDetailVO get(Long itemId) {
        try {
            String cached = redis.opsForValue().get(KEY_PREFIX + itemId);
            if (cached != null) {
                return objectMapper.readValue(cached, ItemDetailVO.class);
            }
        } catch (Exception e) {
            log.warn("读取商品详情缓存失败 itemId={}: {}", itemId, e.getMessage());
        }
        return null;
    }

    public void put(Long itemId, ItemDetailVO vo) {
        try {
            redis.opsForValue().set(KEY_PREFIX + itemId, objectMapper.writeValueAsString(vo), TTL);
        } catch (Exception e) {
            log.warn("写入商品详情缓存失败 itemId={}: {}", itemId, e.getMessage());
        }
    }

    public void evict(Long itemId) {
        try {
            redis.delete(KEY_PREFIX + itemId);
        } catch (Exception e) {
            log.warn("清除商品详情缓存失败 itemId={}: {}", itemId, e.getMessage());
        }
    }

    public boolean exists(Long itemId) {
        try {
            return Boolean.TRUE.equals(redis.hasKey(KEY_PREFIX + itemId));
        } catch (Exception e) {
            return false;
        }
    }

    /** 仅供诊断/测试：当前存在的详情缓存键 */
    public Set<String> keys() {
        try {
            Set<String> keys = redis.keys(KEY_PREFIX + "*");
            return keys == null ? Set.of() : keys;
        } catch (Exception e) {
            return Set.of();
        }
    }
}
