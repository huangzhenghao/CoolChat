package com.coolchat.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

@Data
public class SendMsgDTO {

    @NotNull(message = "会话不能为空")
    private Long conversationId;

    private String content;

    private Integer contentType;

    private Integer duration;

    private String clientMsgId;

    private Long replyToId;
}
