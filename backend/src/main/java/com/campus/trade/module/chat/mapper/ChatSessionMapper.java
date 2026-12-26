package com.campus.trade.module.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.trade.module.chat.entity.ChatSession;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ChatSessionMapper extends BaseMapper<ChatSession> {

    /** 新消息到达：更新最后一条摘要与时间，对应接收方未读 +1 */
    @Update("UPDATE chat_session SET last_msg = #{lastMsg}, last_time = NOW(), " +
            "unread_a = unread_a + #{incA}, unread_b = unread_b + #{incB}, updated_at = NOW() WHERE id = #{id}")
    int touch(@Param("id") Long id, @Param("lastMsg") String lastMsg, @Param("incA") int incA, @Param("incB") int incB);

    /**
     * D28 精确清零未读：只清 id <= lastMsgId 的已读，未读数重算为「id > lastMsgId 且 status != 2」的条数，
     * 并发新到的消息不会被吞掉。
     */
    @Update("UPDATE chat_session SET " +
            "unread_a = CASE WHEN user_a = #{userId} THEN " +
            "  (SELECT COUNT(*) FROM chat_message m WHERE m.session_id = chat_session.id AND m.to_user = #{userId} AND m.id > #{lastMsgId} AND m.status <> 2) " +
            "  ELSE unread_a END, " +
            "unread_b = CASE WHEN user_b = #{userId} THEN " +
            "  (SELECT COUNT(*) FROM chat_message m WHERE m.session_id = chat_session.id AND m.to_user = #{userId} AND m.id > #{lastMsgId} AND m.status <> 2) " +
            "  ELSE unread_b END, " +
            "updated_at = NOW() " +
            "WHERE id = #{sessionId} AND (user_a = #{userId} OR user_b = #{userId})")
    int clearUnread(@Param("sessionId") Long sessionId, @Param("userId") Long userId, @Param("lastMsgId") Long lastMsgId);

    /** 我的未读总数（导航栏红点） */
    @Select("SELECT COALESCE(SUM(CASE WHEN user_a = #{userId} THEN unread_a ELSE unread_b END), 0) " +
            "FROM chat_session WHERE user_a = #{userId} OR user_b = #{userId}")
    long sumUnread(@Param("userId") Long userId);
}
