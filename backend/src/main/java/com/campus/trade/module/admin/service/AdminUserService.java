package com.campus.trade.module.admin.service;

import com.campus.trade.common.result.PageResult;
import com.campus.trade.module.admin.dto.AdminUserVO;

public interface AdminUserService {

    PageResult<AdminUserVO> list(String keyword, Integer status, long page, long size);

    /** 修改用户状态：禁用时立即踢 WS + 下架其在售商品（source=2） */
    void updateStatus(Long operatorId, Long userId, int status, String remark);
}
