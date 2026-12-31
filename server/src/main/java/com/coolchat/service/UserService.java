package com.coolchat.service;

import com.coolchat.dto.LoginDTO;
import com.coolchat.dto.RegisterDTO;
import com.coolchat.dto.UpdateProfileDTO;
import com.coolchat.vo.LoginVO;
import com.coolchat.vo.UserVO;

public interface UserService {

    void register(RegisterDTO dto);

    LoginVO login(LoginDTO dto);

    UserVO getById(Long id);

    UserVO updateProfile(Long userId, UpdateProfileDTO dto);

    UserVO updateAvatar(Long userId, String avatarUrl);
}
