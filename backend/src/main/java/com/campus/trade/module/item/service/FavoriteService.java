package com.campus.trade.module.item.service;

import com.campus.trade.common.result.PageResult;
import com.campus.trade.module.item.dto.ItemListVO;

public interface FavoriteService {

    void add(Long userId, Long itemId);

    void remove(Long userId, Long itemId);

    PageResult<ItemListVO> page(Long userId, long page, long size);
}
