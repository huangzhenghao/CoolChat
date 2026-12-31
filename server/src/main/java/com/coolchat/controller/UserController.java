package com.coolchat.controller;

import com.coolchat.dto.UpdateProfileDTO;
import com.coolchat.service.UserService;
import com.coolchat.util.Result;
import com.coolchat.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PutMapping("/profile")
    public Result<UserVO> updateProfile(
            @RequestAttribute("userId") Long userId,
            @RequestBody UpdateProfileDTO dto) {
        return Result.success(userService.updateProfile(userId, dto));
    }
}
