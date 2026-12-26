package com.campus.trade.module.item.service;

import com.campus.trade.module.item.mapper.ItemMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * 浏览量异步 +1（不阻塞详情响应；@Async 线程无 UserContext）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ItemViewService {

    private final ItemMapper itemMapper;

    @Async
    public void incrementViewCount(Long itemId) {
        try {
            itemMapper.increaseViewCount(itemId);
        } catch (Exception e) {
            log.warn("异步增加浏览量失败 itemId={}: {}", itemId, e.getMessage());
        }
    }
}
