package com.coolchat.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.coolchat.dto.FriendApplyDTO;
import com.coolchat.dto.FriendConfirmDTO;
import com.coolchat.dto.FriendRemarkDTO;
import com.coolchat.entity.Conversation;
import com.coolchat.entity.FriendRelation;
import com.coolchat.entity.Message;
import com.coolchat.entity.User;
import com.coolchat.entity.UserBlock;
import com.coolchat.exception.BizException;
import com.coolchat.mapper.ConversationMapper;
import com.coolchat.mapper.FriendRelationMapper;
import com.coolchat.mapper.MessageMapper;
import com.coolchat.mapper.UserBlockMapper;
import com.coolchat.mapper.UserMapper;
import com.coolchat.service.FriendService;
import com.coolchat.vo.FriendVO;
import com.coolchat.vo.UserVO;
import com.coolchat.ws.ChatWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FriendServiceImpl implements FriendService {

    private static final int STATUS_PENDING = 1;
    private static final int STATUS_FRIEND = 2;

    private final FriendRelationMapper friendRelationMapper;
    private final UserMapper userMapper;
    private final ConversationMapper conversationMapper;
    private final MessageMapper messageMapper;
    private final UserBlockMapper userBlockMapper;
    private final ChatWebSocketHandler chatWebSocketHandler;

    @Override
    public List<FriendVO> listFriends(Long userId) {
        List<FriendRelation> relations = friendRelationMapper.selectList(
                new LambdaQueryWrapper<FriendRelation>()
                        .eq(FriendRelation::getUserId, userId)
                        .eq(FriendRelation::getStatus, STATUS_FRIEND)
        );
        return relations.stream().map(r -> {
            User friend = userMapper.selectById(r.getFriendId());
            if (friend == null) return null;
            FriendVO vo = FriendVO.of(friend.getId(), UserVO.from(friend), STATUS_FRIEND);
            vo.setRemark(r.getRemark());
            fillPresence(vo, friend);
            return vo;
        }).filter(Objects::nonNull).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void apply(Long userId, FriendApplyDTO dto) {
        User target = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getTargetUsername())
        );
        if (target == null) {
            throw new BizException("用户不存在");
        }
        if (target.getId().equals(userId)) {
            throw new BizException("不能添加自己");
        }
        if (isBlocked(target.getId(), userId)) {
            throw new BizException("对方已将你拉黑");
        }
        if (isBlocked(userId, target.getId())) {
            throw new BizException("请先解除拉黑");
        }

        FriendRelation existing = findRelation(userId, target.getId());
        if (existing != null) {
            if (existing.getStatus() == STATUS_FRIEND) {
                throw new BizException("已是好友");
            }
            throw new BizException("好友申请已存在");
        }

        // 对方已向我发过申请：直接成为好友，避免双向待确认记录冲突
        FriendRelation reverse = findRelation(target.getId(), userId);
        if (reverse != null) {
            if (reverse.getStatus() == STATUS_FRIEND) {
                throw new BizException("已是好友");
            }
            reverse.setStatus(STATUS_FRIEND);
            friendRelationMapper.updateById(reverse);
            insertFriendRow(userId, target.getId());
            pushFriendEvent(target.getId(), "friendAccept", userId);
            return;
        }

        String applyMessage = dto.getApplyMessage() == null ? null : dto.getApplyMessage().trim();
        if (StrUtil.isBlank(applyMessage)) {
            applyMessage = null;
        }

        FriendRelation relation = new FriendRelation();
        relation.setUserId(userId);
        relation.setFriendId(target.getId());
        relation.setStatus(STATUS_PENDING);
        relation.setApplyMessage(applyMessage);
        friendRelationMapper.insert(relation);

        pushFriendEvent(target.getId(), "friendApply", userId);
    }

    @Override
    @Transactional
    public void confirm(Long userId, FriendConfirmDTO dto) {
        FriendRelation relation = friendRelationMapper.selectOne(
                new LambdaQueryWrapper<FriendRelation>()
                        .eq(FriendRelation::getFriendId, userId)
                        .eq(FriendRelation::getUserId, dto.getFriendId())
                        .eq(FriendRelation::getStatus, STATUS_PENDING)
        );
        if (relation == null) {
            throw new BizException("好友申请不存在或已被处理");
        }

        relation.setStatus(STATUS_FRIEND);
        friendRelationMapper.updateById(relation);

        FriendRelation reverse = findRelation(userId, dto.getFriendId());
        if (reverse == null) {
            insertFriendRow(userId, dto.getFriendId());
        } else if (reverse.getStatus() != STATUS_FRIEND) {
            reverse.setStatus(STATUS_FRIEND);
            friendRelationMapper.updateById(reverse);
        }

        pushFriendEvent(dto.getFriendId(), "friendAccept", userId);
    }

    @Override
    @Transactional
    public void reject(Long userId, FriendConfirmDTO dto) {
        FriendRelation relation = friendRelationMapper.selectOne(
                new LambdaQueryWrapper<FriendRelation>()
                        .eq(FriendRelation::getFriendId, userId)
                        .eq(FriendRelation::getUserId, dto.getFriendId())
                        .eq(FriendRelation::getStatus, STATUS_PENDING)
        );
        if (relation == null) {
            throw new BizException("好友申请不存在或已被处理");
        }
        friendRelationMapper.deleteById(relation.getId());
    }

    @Override
    @Transactional
    public void deleteFriend(Long userId, FriendConfirmDTO dto) {
        Long friendId = dto.getFriendId();
        if (friendId == null || friendId.equals(userId)) {
            throw new BizException("参数错误");
        }

        int deleted = removeFriendRelations(userId, friendId);
        if (deleted == 0) {
            throw new BizException("对方不是您的好友");
        }
        removeSingleConversation(userId, friendId);
        pushFriendEvent(friendId, "friendDelete", userId);
    }

    @Override
    @Transactional
    public void updateRemark(Long userId, FriendRemarkDTO dto) {
        Long friendId = dto.getFriendId();
        if (friendId == null || friendId.equals(userId)) {
            throw new BizException("参数错误");
        }
        FriendRelation relation = findRelation(userId, friendId);
        if (relation == null || relation.getStatus() != STATUS_FRIEND) {
            throw new BizException("对方不是您的好友");
        }
        String remark = dto.getRemark() == null ? null : dto.getRemark().trim();
        String value = StrUtil.isBlank(remark) ? null : remark;
        friendRelationMapper.update(null, new LambdaUpdateWrapper<FriendRelation>()
                .eq(FriendRelation::getId, relation.getId())
                .set(FriendRelation::getRemark, value));
    }

    @Override
    @Transactional
    public void block(Long userId, FriendConfirmDTO dto) {
        Long friendId = dto.getFriendId();
        if (friendId == null || friendId.equals(userId)) {
            throw new BizException("参数错误");
        }
        User target = userMapper.selectById(friendId);
        if (target == null) {
            throw new BizException("用户不存在");
        }
        UserBlock existing = userBlockMapper.selectOne(
                new LambdaQueryWrapper<UserBlock>()
                        .eq(UserBlock::getUserId, userId)
                        .eq(UserBlock::getBlockedUserId, friendId)
                        .last("LIMIT 1")
        );
        if (existing == null) {
            UserBlock block = new UserBlock();
            block.setUserId(userId);
            block.setBlockedUserId(friendId);
            userBlockMapper.insert(block);
        }
        removeFriendRelations(userId, friendId);
        removeSingleConversation(userId, friendId);
        pushFriendEvent(friendId, "friendDelete", userId);
    }

    @Override
    @Transactional
    public void unblock(Long userId, FriendConfirmDTO dto) {
        Long blockedId = dto.getFriendId();
        if (blockedId == null || blockedId.equals(userId)) {
            throw new BizException("参数错误");
        }
        userBlockMapper.delete(
                new LambdaQueryWrapper<UserBlock>()
                        .eq(UserBlock::getUserId, userId)
                        .eq(UserBlock::getBlockedUserId, blockedId)
        );
    }

    @Override
    public List<FriendVO> blockedList(Long userId) {
        List<UserBlock> blocks = userBlockMapper.selectList(
                new LambdaQueryWrapper<UserBlock>()
                        .eq(UserBlock::getUserId, userId)
                        .orderByDesc(UserBlock::getId)
        );
        return blocks.stream().map(b -> {
            User user = userMapper.selectById(b.getBlockedUserId());
            if (user == null) return null;
            FriendVO vo = FriendVO.of(user.getId(), UserVO.from(user), 0);
            fillPresence(vo, user);
            return vo;
        }).filter(Objects::nonNull).collect(Collectors.toList());
    }

    @Override
    public List<FriendVO> pendingRequests(Long userId) {
        List<FriendRelation> relations = friendRelationMapper.selectList(
                new LambdaQueryWrapper<FriendRelation>()
                        .eq(FriendRelation::getFriendId, userId)
                        .eq(FriendRelation::getStatus, STATUS_PENDING)
        );
        return relations.stream().map(r -> {
            User applicant = userMapper.selectById(r.getUserId());
            if (applicant == null) return null;
            FriendVO vo = FriendVO.of(applicant.getId(), UserVO.from(applicant), STATUS_PENDING);
            vo.setApplyMessage(r.getApplyMessage());
            fillPresence(vo, applicant);
            return vo;
        }).filter(Objects::nonNull).collect(Collectors.toList());
    }

    @Override
    public List<FriendVO> search(String keyword, Long currentUserId) {
        Set<Long> blockedIds = userBlockMapper.selectList(
                new LambdaQueryWrapper<UserBlock>()
                        .eq(UserBlock::getUserId, currentUserId)
                        .or()
                        .eq(UserBlock::getBlockedUserId, currentUserId)
        ).stream().map(b -> b.getUserId().equals(currentUserId) ? b.getBlockedUserId() : b.getUserId())
                .collect(Collectors.toSet());

        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>();
        if (StrUtil.isNotBlank(keyword)) {
            wrapper.and(w -> w.like(User::getUsername, keyword).or().like(User::getNickname, keyword));
        }
        wrapper.ne(User::getId, currentUserId).last("LIMIT 20");
        List<User> users = userMapper.selectList(wrapper);

        if (blockedIds.isEmpty()) {
            return users.stream().map(u -> {
                FriendRelation rel = findRelation(currentUserId, u.getId());
                int status = (rel != null) ? rel.getStatus() : 0;
                FriendVO vo = FriendVO.of(u.getId(), UserVO.from(u), status);
                fillPresence(vo, u);
                return vo;
            }).collect(Collectors.toList());
        }
        return users.stream()
                .filter(u -> !blockedIds.contains(u.getId()))
                .map(u -> {
                    FriendRelation rel = findRelation(currentUserId, u.getId());
                    int status = (rel != null) ? rel.getStatus() : 0;
                    FriendVO vo = FriendVO.of(u.getId(), UserVO.from(u), status);
                    fillPresence(vo, u);
                    return vo;
                }).collect(Collectors.toList());
    }

    private void fillPresence(FriendVO vo, User user) {
        vo.setOnline(chatWebSocketHandler.isOnline(user.getId()));
        vo.setLastSeenAt(user.getLastSeenAt() != null ? user.getLastSeenAt().toString() : null);
    }

    private int removeFriendRelations(Long userId, Long friendId) {
        int deleted = friendRelationMapper.delete(
                new LambdaQueryWrapper<FriendRelation>()
                        .eq(FriendRelation::getUserId, userId)
                        .eq(FriendRelation::getFriendId, friendId)
        );
        deleted += friendRelationMapper.delete(
                new LambdaQueryWrapper<FriendRelation>()
                        .eq(FriendRelation::getUserId, friendId)
                        .eq(FriendRelation::getFriendId, userId)
        );
        return deleted;
    }

    private void removeSingleConversation(Long userId, Long friendId) {
        Long pairOwner = Math.min(userId, friendId);
        Long pairPeer = Math.max(userId, friendId);
        Conversation conv = conversationMapper.selectOne(
                new LambdaQueryWrapper<Conversation>()
                        .eq(Conversation::getType, 1)
                        .eq(Conversation::getOwnerId, pairOwner)
                        .eq(Conversation::getPeerId, pairPeer)
                        .last("LIMIT 1")
        );
        if (conv != null) {
            messageMapper.delete(new LambdaQueryWrapper<Message>()
                    .eq(Message::getConversationId, conv.getId()));
            conversationMapper.deleteById(conv.getId());
        }
    }

    private boolean isBlocked(Long blockerId, Long blockedId) {
        Long count = userBlockMapper.selectCount(
                new LambdaQueryWrapper<UserBlock>()
                        .eq(UserBlock::getUserId, blockerId)
                        .eq(UserBlock::getBlockedUserId, blockedId)
        );
        return count != null && count > 0;
    }

    private FriendRelation findRelation(Long userId, Long friendId) {
        return friendRelationMapper.selectOne(
                new LambdaQueryWrapper<FriendRelation>()
                        .eq(FriendRelation::getUserId, userId)
                        .eq(FriendRelation::getFriendId, friendId)
        );
    }

    private void insertFriendRow(Long userId, Long friendId) {
        FriendRelation row = new FriendRelation();
        row.setUserId(userId);
        row.setFriendId(friendId);
        row.setStatus(STATUS_FRIEND);
        friendRelationMapper.insert(row);
    }

    private void pushFriendEvent(Long targetUserId, String type, Long fromUserId) {
        JSONObject payload = new JSONObject();
        payload.set("type", type);
        payload.set("userId", fromUserId);
        chatWebSocketHandler.pushToUser(String.valueOf(targetUserId), payload);
    }
}
