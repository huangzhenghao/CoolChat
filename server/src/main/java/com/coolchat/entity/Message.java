package com.coolchat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("message")
public class Message {

    @TableId(type = IdType.AUTO)
    private Long id;

    public void setId(Object id) {
        this.id = id instanceof Long ? (Long) id : Long.parseLong(id.toString());
    }

    private Long conversationId;

    public void setConversationId(Object v) {
        this.conversationId = v instanceof Long ? (Long) v : Long.parseLong(v.toString());
    }

    private Long senderId;

    public void setSenderId(Object v) {
        this.senderId = v instanceof Long ? (Long) v : Long.parseLong(v.toString());
    }

    private Integer contentType;

    private String content;

    private Integer duration;

    private Integer status;

    private String clientMsgId;

    private Long replyToId;

    public void setReplyToId(Object v) {
        this.replyToId = v == null ? null : (v instanceof Long ? (Long) v : Long.parseLong(v.toString()));
    }

    private Long replyToSenderId;

    public void setReplyToSenderId(Object v) {
        this.replyToSenderId = v == null ? null : (v instanceof Long ? (Long) v : Long.parseLong(v.toString()));
    }

    private String replyToSenderName;

    private String replyToContent;

    private LocalDateTime createdAt;
}
