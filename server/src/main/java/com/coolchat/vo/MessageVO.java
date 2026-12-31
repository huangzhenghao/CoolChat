package com.coolchat.vo;

import com.coolchat.entity.Message;
import lombok.Data;

@Data
public class MessageVO {

    private Long id;

    private Long conversationId;

    private Long senderId;

    private Integer contentType;

    private String content;

    private Integer duration;

    private Integer status;

    private String clientMsgId;

    private Long replyToId;

    private Long replyToSenderId;

    private String replyToSenderName;

    private String replyToContent;

    private String createdAt;

    public static MessageVO from(Message msg) {
        MessageVO vo = new MessageVO();
        vo.setId(msg.getId());
        vo.setConversationId(msg.getConversationId());
        vo.setSenderId(msg.getSenderId());
        vo.setContentType(msg.getContentType());
        vo.setContent(msg.getContent());
        vo.setDuration(msg.getDuration());
        vo.setStatus(msg.getStatus());
        vo.setClientMsgId(msg.getClientMsgId());
        vo.setReplyToId(msg.getReplyToId());
        vo.setReplyToSenderId(msg.getReplyToSenderId());
        vo.setReplyToSenderName(msg.getReplyToSenderName());
        vo.setReplyToContent(msg.getReplyToContent());
        vo.setCreatedAt(msg.getCreatedAt() != null ? msg.getCreatedAt().toString() : null);
        return vo;
    }
}
