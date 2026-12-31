package com.coolchat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("friend_relation")
public class FriendRelation {

    @TableId(type = IdType.AUTO)
    private Long id;

    public Long getId() { return id; }
    public void setId(Object id) { this.id = id instanceof Long ? (Long) id : Long.valueOf(id.toString()); }

    private Long userId;
    public void setUserId(Object v) { this.userId = v instanceof Long ? (Long) v : Long.valueOf(v.toString()); }

    private Long friendId;
    public void setFriendId(Object v) { this.friendId = v instanceof Long ? (Long) v : Long.valueOf(v.toString()); }

    private Integer status;

    private String remark;

    private String applyMessage;

    private LocalDateTime createdAt;
}
