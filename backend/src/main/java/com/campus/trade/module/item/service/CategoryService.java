package com.campus.trade.module.item.service;

import com.campus.trade.module.item.dto.CategoryVO;

import java.util.List;

public interface CategoryService {

    List<CategoryVO> tree();

    void evictCache();
}
