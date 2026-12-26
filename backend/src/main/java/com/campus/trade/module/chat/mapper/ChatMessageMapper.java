package com.campus.trade.module.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.trade.module.chat.entity.ChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ChatMessageMapper extends BaseMapper<ChatMessage> {

    /** 已读：仅把 id <= lastMsgId 的我收到的消息标为已读（并发新消息不被标记） */
    @Update("UPDATE chat_message SET status = 2, updated_at = NOW() " +
            "WHERE session_id = #{sessionId} AND to_user = #{userId} AND id <= #{lastMsgId} AND status = 0")
    int markRead(@Param("sessionId") Long sessionId, @Param("userId") Long userId, @Param("lastMsgId") Long lastMsgId);

    /** 精确未读数：该会话中我收到的、id > lastMsgId 且未读的消息条数 */
    @Select("SELECT COUNT(*) FROM chat_message WHERE session_id = #{sessionId} AND to_user = #{userId} AND id > #{lastMsgId} AND status <> 2")
    int countUnreadAfter(@Param("sessionId") Long sessionId, @Param("userId") Long userId, @Param("lastMsgId") Long lastMsgId);
}
