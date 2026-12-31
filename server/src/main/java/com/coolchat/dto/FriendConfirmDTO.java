package com.coolchat.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

@Data
public class FriendConfirmDTO {

    @NotNull(message = "好友ID不能为空")
    private Long friendId;
}
