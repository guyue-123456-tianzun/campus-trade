package com.campus.trade.module.chat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 聊天消息：id 自增即消息序号 seq；client_msg_id 唯一索引做幂等去重；status 仅 0 已发送 / 2 已读（D28）。
 */
@Data
@TableName("chat_message")
public class ChatMessage {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long sessionId;
    private Long fromUser;
    private Long toUser;
    /** 1 文本 / 2 图片(占位不实现) / 3 商品卡片 / 4 订单卡片 / 5 系统 */
    private Integer type;
    private String content;
    private String clientMsgId;
    /** 0 已发送 / 2 已读 */
    private Integer status;
    private Integer isRecalled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
