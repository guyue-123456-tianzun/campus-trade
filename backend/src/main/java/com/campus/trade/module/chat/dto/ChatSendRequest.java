package com.campus.trade.module.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发送文本消息（WebSocket TEXT 帧与 HTTP 兜底 POST /api/chat/messages 共用）。
 * from_user 一律取服务端会话，不接受客户端传入。
 */
@Data
public class ChatSendRequest {

    @NotNull(message = "接收人不能为空")
    private Long toUserId;

    private Long itemId;

    @NotBlank(message = "消息内容不能为空")
    private String content;

    @NotBlank(message = "clientMsgId 不能为空")
    @Size(max = 64, message = "clientMsgId 最多 64 字符")
    private String clientMsgId;
}
