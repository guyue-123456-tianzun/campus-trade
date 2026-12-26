package com.campus.trade.module.chat.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ChatSessionCreateRequest {

    @NotNull(message = "对方用户不能为空")
    private Long targetUserId;

    /** 可空；为 0/null 表示无商品上下文 */
    private Long itemId;
}
