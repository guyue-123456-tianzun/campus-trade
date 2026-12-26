package com.campus.trade.module.admin.service;

import com.campus.trade.common.result.PageResult;
import com.campus.trade.module.admin.dto.AdminOrderMessagesVO;
import com.campus.trade.module.admin.dto.AdminOrderVO;

public interface AdminOrderService {

    PageResult<AdminOrderVO> list(Integer status, String keyword, long page, long size);

    /** 仲裁聊天取证（D27）：仅该订单 buyer↔seller 关于该 item 的唯一会话 */
    AdminOrderMessagesVO orderMessages(Long orderId, Long lastId, Integer size);
}
