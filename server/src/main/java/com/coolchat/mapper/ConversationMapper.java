package com.coolchat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.coolchat.entity.Conversation;
import com.coolchat.vo.UnreadCountVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface ConversationMapper extends BaseMapper<Conversation> {

    @Select("<script>" +
            "SELECT m.conversation_id AS conversationId, COUNT(*) AS unreadCount " +
            "FROM message m JOIN conversation c ON c.id = m.conversation_id " +
            "LEFT JOIN conversation_setting s ON s.conversation_id = c.id AND s.user_id = #{userId} " +
            "WHERE m.conversation_id IN " +
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> " +
            "AND m.sender_id &lt;&gt; #{userId} " +
            "AND m.id &gt; GREATEST(" +
            "IF(c.owner_id = #{userId}, COALESCE(c.owner_last_read_msg_id, 0), COALESCE(c.peer_last_read_msg_id, 0)), " +
            "COALESCE(s.cleared_before_msg_id, 0)) " +
            "GROUP BY m.conversation_id" +
            "</script>")
    List<UnreadCountVO> countUnreadByConversations(@Param("ids") List<Long> ids, @Param("userId") Long userId);
}
