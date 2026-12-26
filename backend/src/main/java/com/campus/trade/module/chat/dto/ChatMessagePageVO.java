package com.campus.trade.module.chat.dto;

import java.util.List;

/**
 * 消息分页/增量结果：list + hasMore（sinceId 模式按 id 升序；lastId 历史模式按 id 降序）。
 */
public record ChatMessagePageVO(List<ChatMessageVO> list, boolean hasMore) {
}
