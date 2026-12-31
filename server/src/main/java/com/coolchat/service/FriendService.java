package com.coolchat.service;

import com.coolchat.dto.FriendApplyDTO;
import com.coolchat.dto.FriendConfirmDTO;
import com.coolchat.dto.FriendRemarkDTO;
import com.coolchat.vo.FriendVO;

import java.util.List;

public interface FriendService {

    List<FriendVO> listFriends(Long userId);

    void apply(Long userId, FriendApplyDTO dto);

    void confirm(Long userId, FriendConfirmDTO dto);

    void reject(Long userId, FriendConfirmDTO dto);

    void deleteFriend(Long userId, FriendConfirmDTO dto);

    void updateRemark(Long userId, FriendRemarkDTO dto);

    void block(Long userId, FriendConfirmDTO dto);

    void unblock(Long userId, FriendConfirmDTO dto);

    List<FriendVO> blockedList(Long userId);

    List<FriendVO> pendingRequests(Long userId);

    List<FriendVO> search(String keyword, Long currentUserId);
}
