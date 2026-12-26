package com.campus.trade.module.item.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.trade.common.exception.BizException;
import com.campus.trade.common.result.ErrorCode;
import com.campus.trade.common.result.PageResult;
import com.campus.trade.module.item.converter.ItemConverter;
import com.campus.trade.module.item.dto.ItemListVO;
import com.campus.trade.module.item.entity.Favorite;
import com.campus.trade.module.item.entity.Item;
import com.campus.trade.module.item.mapper.FavoriteMapper;
import com.campus.trade.module.item.mapper.ItemMapper;
import com.campus.trade.module.item.service.FavoriteService;
import com.campus.trade.module.item.service.ItemDetailCacheService;
import com.campus.trade.module.recommend.entity.UserBehavior;
import com.campus.trade.module.recommend.mapper.UserBehaviorMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 收藏（T2.7）：幂等（uk_user_item）；fav_count 联动；成功收藏记 user_behavior（type=2, weight=3）。
 */
@Service
@RequiredArgsConstructor
public class FavoriteServiceImpl implements FavoriteService {

    private final FavoriteMapper favoriteMapper;
    private final ItemMapper itemMapper;
    private final UserBehaviorMapper userBehaviorMapper;
    private final ItemDetailCacheService detailCacheService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void add(Long userId, Long itemId) {
        Item item = itemMapper.selectById(itemId);
        if (item == null || item.getStatus() == null || item.getStatus() == 6) {
            throw new BizException(ErrorCode.ITEM_NOT_FOUND);
        }
        int status = item.getStatus();
        if (status == 0 || status == 4 || status == 5) {
            throw new BizException(ErrorCode.ITEM_OFF_SHELF);
        }
        boolean inserted = false;
        try {
            Favorite favorite = new Favorite();
            favorite.setUserId(userId);
            favorite.setItemId(itemId);
            favoriteMapper.insert(favorite);
            inserted = true;
        } catch (DuplicateKeyException ignored) {
            // 幂等：已收藏直接返回成功，不重复加计数/记行为
        }
        if (inserted) {
            itemMapper.increaseFavCount(itemId);
            UserBehavior behavior = new UserBehavior();
            behavior.setUserId(userId);
            behavior.setItemId(itemId);
            behavior.setType(2);
            behavior.setWeight(3);
            userBehaviorMapper.insert(behavior);
        }
        detailCacheService.evict(itemId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(Long userId, Long itemId) {
        int deleted = favoriteMapper.delete(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getItemId, itemId));
        if (deleted > 0) {
            itemMapper.decreaseFavCount(itemId);
        }
        detailCacheService.evict(itemId);
    }

    @Override
    public PageResult<ItemListVO> page(Long userId, long page, long size) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), 50);
        Page<Favorite> result = favoriteMapper.selectPage(new Page<>(safePage, safeSize),
                new LambdaQueryWrapper<Favorite>().eq(Favorite::getUserId, userId).orderByDesc(Favorite::getId));
        List<Long> itemIds = result.getRecords().stream().map(Favorite::getItemId).toList();
        if (itemIds.isEmpty()) {
            return PageResult.of(List.of(), result.getTotal(), safePage, safeSize);
        }
        Map<Long, Item> itemMap = new HashMap<>();
        for (Item item : itemMapper.selectBatchIds(itemIds)) {
            itemMap.put(item.getId(), item);
        }
        List<ItemListVO> list = new ArrayList<>();
        for (Long itemId : itemIds) {
            Item item = itemMap.get(itemId);
            if (item != null) {
                list.add(ItemConverter.toListVO(item, List.of(), true));
            }
        }
        return PageResult.of(list, result.getTotal(), safePage, safeSize);
    }
}
