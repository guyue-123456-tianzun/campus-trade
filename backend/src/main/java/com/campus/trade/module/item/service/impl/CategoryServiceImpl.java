package com.campus.trade.module.item.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.trade.module.item.dto.CategoryVO;
import com.campus.trade.module.item.entity.Category;
import com.campus.trade.module.item.mapper.CategoryMapper;
import com.campus.trade.module.item.service.CategoryService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 分类树：两级结构；Redis 缓存 1 小时（Cache Aside，后台改分类时调用 evictCache）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    public static final String CACHE_KEY = "cache:category:tree";
    private static final Duration TTL = Duration.ofHours(1);

    private final CategoryMapper categoryMapper;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    @Override
    public List<CategoryVO> tree() {
        try {
            String cached = redis.opsForValue().get(CACHE_KEY);
            if (cached != null) {
                return objectMapper.readValue(cached, new TypeReference<List<CategoryVO>>() {
                });
            }
        } catch (Exception e) {
            log.warn("读取分类树缓存失败，回源 DB: {}", e.getMessage());
        }

        List<Category> all = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .eq(Category::getStatus, 1)
                .orderByAsc(Category::getSort)
                .orderByAsc(Category::getId));

        List<CategoryVO> roots = new ArrayList<>();
        Map<Long, CategoryVO> index = new LinkedHashMap<>();
        for (Category c : all) {
            if (c.getParentId() != null && c.getParentId() == 0L && c.getStatus() == 1) {
                CategoryVO vo = new CategoryVO(c.getId(), 0L, c.getName(), c.getSort(), new ArrayList<>());
                index.put(c.getId(), vo);
                roots.add(vo);
            }
        }
        for (Category c : all) {
            if (c.getParentId() != null && c.getParentId() != 0L) {
                CategoryVO parent = index.get(c.getParentId());
                if (parent != null) {
                    parent.getChildren().add(new CategoryVO(c.getId(), c.getParentId(), c.getName(), c.getSort(), new ArrayList<>()));
                }
            }
        }

        try {
            redis.opsForValue().set(CACHE_KEY, objectMapper.writeValueAsString(roots), TTL);
        } catch (Exception e) {
            log.warn("写入分类树缓存失败: {}", e.getMessage());
        }
        return roots;
    }

    @Override
    public void evictCache() {
        try {
            redis.delete(CACHE_KEY);
        } catch (Exception e) {
            log.warn("清除分类树缓存失败: {}", e.getMessage());
        }
    }
}
