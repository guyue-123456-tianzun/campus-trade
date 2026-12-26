package com.campus.trade.module.item.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 分类树节点（两级）；会被 JSON 序列化进 Redis 缓存，需保留无参构造。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CategoryVO {

    private Long id;
    private Long parentId;
    private String name;
    private Integer sort;
    private List<CategoryVO> children = new ArrayList<>();
}
