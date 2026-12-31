package com.coolchat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("conversation")
public class Conversation {

    @TableId(type = IdType.AUTO)
    private Long id;

    public void setId(Object id) {
        this.id = id instanceof Long ? (Long) id : Long.parseLong(id.toString());
    }

    private Integer type;

    private Long ownerId;

    public void setOwnerId(Object v) {
        this.ownerId = v instanceof Long ? (Long) v : Long.parseLong(v.toString());
    }

    private Long peerId;

    public void setPeerId(Object v) {
        this.peerId = v instanceof Long ? (Long) v : Long.parseLong(v.toString());
    }

    private Long ownerLastReadMsgId;

    public void setOwnerLastReadMsgId(Object v) {
        this.ownerLastReadMsgId = v == null ? null : (v instanceof Long ? (Long) v : Long.parseLong(v.toString()));
    }

    private Long peerLastReadMsgId;

    public void setPeerLastReadMsgId(Object v) {
        this.peerLastReadMsgId = v == null ? null : (v instanceof Long ? (Long) v : Long.parseLong(v.toString()));
    }

    private Long lastMsgId;

    public void setLastMsgId(Object v) {
        this.lastMsgId = v instanceof Long ? (Long) v : Long.parseLong(v.toString());
    }

    private String lastMsgPreview;

    private LocalDateTime lastMsgTime;

    private LocalDateTime createdAt;
}
