package com.coolchat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.coolchat.dto.LoginDTO;
import com.coolchat.dto.RegisterDTO;
import com.coolchat.dto.UpdateProfileDTO;
import com.coolchat.entity.User;
import com.coolchat.exception.BizException;
import com.coolchat.mapper.UserMapper;
import com.coolchat.service.UserService;
import com.coolchat.util.JwtUtil;
import com.coolchat.vo.LoginVO;
import com.coolchat.vo.UserVO;
import lombok.RequiredArgsConstructor;
import cn.hutool.crypto.digest.BCrypt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;

    @Override
    @Transactional
    public void register(RegisterDTO dto) {
        User existing = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername())
        );
        if (existing != null) {
            throw new BizException("用户名已存在");
        }

        User user = new User();
        user.setUsername(dto.getUsername());
        user.setNickname(dto.getNickname() != null ? dto.getNickname() : dto.getUsername());
        user.setPasswordHash(BCrypt.hashpw(dto.getPassword()));
        user.setStatus(1);
        userMapper.insert(user);
    }

    @Override
    public LoginVO login(LoginDTO dto) {
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername())
        );
        if (user == null) {
            throw new BizException("用户不存在");
        }
        if (!BCrypt.checkpw(dto.getPassword(), user.getPasswordHash())) {
            throw new BizException("密码错误");
        }
        if (user.getStatus() != 1) {
            throw new BizException("账号已被禁用");
        }

        String token = JwtUtil.generate(user.getId(), user.getUsername());
        return LoginVO.of(token, UserVO.from(user));
    }

    @Override
    public UserVO getById(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        return UserVO.from(user);
    }

    @Override
    @Transactional
    public UserVO updateProfile(Long userId, UpdateProfileDTO dto) {
        String nickname = dto.getNickname() == null ? "" : dto.getNickname().trim();
        if (nickname.isEmpty() || nickname.length() > 20) {
            throw new BizException("昵称长度需为 1~20 个字符");
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        userMapper.update(null, new LambdaUpdateWrapper<User>()
                .eq(User::getId, userId)
                .set(User::getNickname, nickname));
        user.setNickname(nickname);
        return UserVO.from(user);
    }

    @Override
    @Transactional
    public UserVO updateAvatar(Long userId, String avatarUrl) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        userMapper.update(null, new LambdaUpdateWrapper<User>()
                .eq(User::getId, userId)
                .set(User::getAvatarUrl, avatarUrl));
        user.setAvatarUrl(avatarUrl);
        return UserVO.from(user);
    }
}
