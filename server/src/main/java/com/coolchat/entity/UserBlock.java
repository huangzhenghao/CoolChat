package com.coolchat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_block")
public class UserBlock {

    @TableId(type = IdType.AUTO)
    private Long id;

    public void setId(Object id) {
        this.id = id instanceof Long ? (Long) id : Long.parseLong(id.toString());
    }

    private Long userId;

    public void setUserId(Object v) {
        this.userId = v instanceof Long ? (Long) v : Long.parseLong(v.toString());
    }

    private Long blockedUserId;

    public void setBlockedUserId(Object v) {
        this.blockedUserId = v instanceof Long ? (Long) v : Long.parseLong(v.toString());
    }

    private LocalDateTime createdAt;
}
