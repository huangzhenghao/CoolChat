package com.coolchat.vo;

import lombok.Data;

@Data
public class ConversationVO {

    private Long id;

    private Integer type;

    private Long ownerId;

    private String ownerNickname;

    private String ownerRemark;

    private String ownerAvatarUrl;

    private Long lastMsgId;

    private String lastMsgPreview;

    private String lastMsgTime;

    private Integer unreadCount;

    private Long peerLastReadMsgId;

    private Boolean pinned;

    private Boolean muted;

    private Boolean peerOnline;

    private String peerLastSeenAt;
}
