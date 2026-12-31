package com.coolchat.vo;

import lombok.Data;

@Data
public class FriendVO {

    private Long friendId;

    private String username;

    private String nickname;

    private String avatarUrl;

    private Integer status;

    private String remark;

    private String applyMessage;

    private Boolean online;

    private String lastSeenAt;

    public static FriendVO of(Long friendId, UserVO user, Integer status) {
        FriendVO vo = new FriendVO();
        vo.setFriendId(friendId);
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setAvatarUrl(user.getAvatarUrl());
        vo.setStatus(status);
        return vo;
    }
}
