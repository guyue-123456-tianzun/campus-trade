package com.campus.trade.module.item.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.trade.module.item.entity.Category;
import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

@Mapper
public interface CategoryMapper extends BaseMapper<Category> {
}
