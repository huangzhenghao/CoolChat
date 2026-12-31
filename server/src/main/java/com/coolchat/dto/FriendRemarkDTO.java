package com.coolchat.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Data
public class FriendRemarkDTO {

    @NotNull(message = "好友ID不能为空")
    private Long friendId;

    @Size(max = 50, message = "备注不能超过50个字符")
    private String remark;
}
