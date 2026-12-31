package com.coolchat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    public void setId(Object id) {
        this.id = id instanceof Long ? (Long) id : Long.parseLong(id.toString());
    }

    private String username;

    private String nickname;

    private String avatarUrl;

    private String passwordHash;

    private Integer status;

    private LocalDateTime lastSeenAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
