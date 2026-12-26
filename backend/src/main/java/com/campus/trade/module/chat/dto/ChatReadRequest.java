package com.campus.trade.module.chat.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ChatReadRequest {

    @NotNull(message = "lastMsgId 不能为空")
    private Long lastMsgId;
}
