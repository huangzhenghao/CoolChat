package com.coolchat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("conversation_setting")
public class ConversationSetting {

    @TableId(type = IdType.AUTO)
    private Long id;

    public void setId(Object id) {
        this.id = id instanceof Long ? (Long) id : Long.parseLong(id.toString());
    }

    private Long conversationId;

    public void setConversationId(Object v) {
        this.conversationId = v instanceof Long ? (Long) v : Long.parseLong(v.toString());
    }

    private Long userId;

    public void setUserId(Object v) {
        this.userId = v instanceof Long ? (Long) v : Long.parseLong(v.toString());
    }

    private Integer pinned;

    private Integer muted;

    private Long clearedBeforeMsgId;

    private LocalDateTime updatedAt;
}
