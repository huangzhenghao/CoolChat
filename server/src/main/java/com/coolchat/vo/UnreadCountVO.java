package com.coolchat.vo;

import lombok.Data;

@Data
public class UnreadCountVO {

    private Long conversationId;

    private Long unreadCount;
}
