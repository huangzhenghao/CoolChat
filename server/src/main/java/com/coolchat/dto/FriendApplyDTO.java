package com.coolchat.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class FriendApplyDTO {

    @NotBlank(message = "目标用户名不能为空")
    private String targetUsername;

    @Size(max = 100, message = "附言不能超过100个字符")
    private String applyMessage;
}
