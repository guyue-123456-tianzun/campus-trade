package com.campus.trade.module.item.service;

import com.campus.trade.common.result.PageResult;
import com.campus.trade.module.item.dto.AdminItemVO;
import com.campus.trade.module.item.dto.ItemDetailVO;
import com.campus.trade.module.item.dto.ItemListVO;
import com.campus.trade.module.item.dto.ItemSaveRequest;
import com.campus.trade.module.item.dto.MyItemVO;

import java.math.BigDecimal;

public interface ItemService {

    PageResult<ItemListVO> page(String keyword, Long categoryId, BigDecimal minPrice, BigDecimal maxPrice,
                                String sort, long page, long size);

    ItemDetailVO detail(Long id, String clientIp);

    Long publish(ItemSaveRequest request);

    void update(Long id, ItemSaveRequest request);

    void offShelf(Long id);

    void relist(Long id);

    void delete(Long id);

    PageResult<MyItemVO> myItems(Long sellerId, Integer status, long page, long size);

    // ---------- 管理后台 ----------

    PageResult<AdminItemVO> adminPage(Integer status, String keyword, long page, long size);

    void audit(Long id, boolean approved, String remark);

    void adminOffShelf(Long id, String remark);
}
