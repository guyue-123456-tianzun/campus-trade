package com.campus.trade.module.chat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 聊天会话：约定 user_a < user_b；item_id NOT NULL（无商品上下文用 0）；
 * uk_users_item(user_a, user_b, item_id) 保证同一对用户同一商品只有一条会话（D12）。
 */
@Data
@TableName("chat_session")
public class ChatSession {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userA;
    private Long userB;
    private Long itemId;
    private String lastMsg;
    private LocalDateTime lastTime;
    private Integer unreadA;
    private Integer unreadB;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
