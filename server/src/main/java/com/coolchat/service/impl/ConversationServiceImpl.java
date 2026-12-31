package com.coolchat.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.coolchat.dto.ConversationSettingDTO;
import com.coolchat.entity.Conversation;
import com.coolchat.entity.ConversationSetting;
import com.coolchat.entity.FriendRelation;
import com.coolchat.entity.Message;
import com.coolchat.entity.User;
import com.coolchat.entity.UserBlock;
import com.coolchat.exception.BizException;
import com.coolchat.mapper.ConversationMapper;
import com.coolchat.mapper.ConversationSettingMapper;
import com.coolchat.mapper.FriendRelationMapper;
import com.coolchat.mapper.MessageMapper;
import com.coolchat.mapper.UserBlockMapper;
import com.coolchat.mapper.UserMapper;
import com.coolchat.service.ConversationService;
import com.coolchat.vo.ConversationVO;
import com.coolchat.vo.UnreadCountVO;
import com.coolchat.ws.ChatWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ConversationServiceImpl implements ConversationService {

    private final ConversationMapper conversationMapper;
    private final ConversationSettingMapper conversationSettingMapper;
    private final FriendRelationMapper friendRelationMapper;
    private final UserBlockMapper userBlockMapper;
    private final UserMapper userMapper;
    private final MessageMapper messageMapper;
    private final ChatWebSocketHandler chatWebSocketHandler;

    @Override
    public List<ConversationVO> listForUser(Long userId) {
        List<Conversation> conversations = conversationMapper.selectList(
                new LambdaQueryWrapper<Conversation>()
                        .eq(Conversation::getType, 1)
                        .and(w -> w.eq(Conversation::getOwnerId, userId)
                                .or()
                                .eq(Conversation::getPeerId, userId))
                        .orderByDesc(Conversation::getLastMsgTime)
                        .orderByDesc(Conversation::getId)
        );
        if (conversations.isEmpty()) {
            return Collections.emptyList();
        }

        Set<Long> peerIds = new HashSet<>();
        for (Conversation conv : conversations) {
            Long peerId = userId.equals(conv.getOwnerId()) ? conv.getPeerId() : conv.getOwnerId();
            if (peerId != null) {
                peerIds.add(peerId);
            }
        }
        Map<Long, User> userMap = peerIds.isEmpty()
                ? Collections.emptyMap()
                : userMapper.selectBatchIds(peerIds).stream()
                        .collect(Collectors.toMap(User::getId, u -> u));

        List<Long> convIds = conversations.stream().map(Conversation::getId).collect(Collectors.toList());
        Map<Long, Long> unreadMap = new HashMap<>();
        for (UnreadCountVO row : conversationMapper.countUnreadByConversations(convIds, userId)) {
            unreadMap.put(row.getConversationId(), row.getUnreadCount() != null ? row.getUnreadCount() : 0L);
        }

        Map<Long, ConversationSetting> settingMap = conversationSettingMapper.selectList(
                new LambdaQueryWrapper<ConversationSetting>()
                        .eq(ConversationSetting::getUserId, userId)
        ).stream().collect(Collectors.toMap(ConversationSetting::getConversationId, s -> s, (a, b) -> a));

        Map<Long, String> remarkMap = new HashMap<>();
        if (!peerIds.isEmpty()) {
            friendRelationMapper.selectList(
                    new LambdaQueryWrapper<FriendRelation>()
                            .eq(FriendRelation::getUserId, userId)
                            .eq(FriendRelation::getStatus, 2)
                            .in(FriendRelation::getFriendId, peerIds)
            ).forEach(r -> {
                if (StrUtil.isNotBlank(r.getRemark())) {
                    remarkMap.put(r.getFriendId(), r.getRemark());
                }
            });
        }

        List<ConversationVO> result = conversations.stream().map(conv -> {
            Long peerId = userId.equals(conv.getOwnerId()) ? conv.getPeerId() : conv.getOwnerId();
            User peer = peerId != null ? userMap.get(peerId) : null;
            ConversationSetting setting = settingMap.get(conv.getId());
            String remark = peerId != null ? remarkMap.get(peerId) : null;
            return toVO(conv, userId, peer, unreadMap.getOrDefault(conv.getId(), 0L), setting, remark);
        }).collect(Collectors.toList());

        result.sort((a, b) -> {
            boolean pa = Boolean.TRUE.equals(a.getPinned());
            boolean pb = Boolean.TRUE.equals(b.getPinned());
            if (pa != pb) return pa ? -1 : 1;
            String ta = a.getLastMsgTime() != null ? a.getLastMsgTime() : "";
            String tb = b.getLastMsgTime() != null ? b.getLastMsgTime() : "";
            return tb.compareTo(ta);
        });
        return result;
    }

    @Override
    @Transactional
    public ConversationVO getOrCreateSingleChat(Long userId, Long friendId) {
        if (userId.equals(friendId)) {
            throw new BizException("不能与自己聊天");
        }
        if (isBlocked(friendId, userId)) {
            throw new BizException("对方已将您拉黑");
        }
        if (isBlocked(userId, friendId)) {
            throw new BizException("请先解除拉黑");
        }

        FriendRelation rel = friendRelationMapper.selectOne(
                new LambdaQueryWrapper<FriendRelation>()
                        .eq(FriendRelation::getUserId, userId)
                        .eq(FriendRelation::getFriendId, friendId)
                        .eq(FriendRelation::getStatus, 2)
        );
        if (rel == null) {
            throw new BizException("对方不是您的好友");
        }

        // 单聊会话按好友对唯一：owner_id 存较小用户 id，peer_id 存较大用户 id
        Long pairOwner = Math.min(userId, friendId);
        Long pairPeer = Math.max(userId, friendId);

        Conversation conv = conversationMapper.selectOne(
                new LambdaQueryWrapper<Conversation>()
                        .eq(Conversation::getType, 1)
                        .eq(Conversation::getOwnerId, pairOwner)
                        .eq(Conversation::getPeerId, pairPeer)
                        .last("LIMIT 1")
        );
        if (conv == null) {
            conv = new Conversation();
            conv.setType(1);
            conv.setOwnerId(pairOwner);
            conv.setPeerId(pairPeer);
            conversationMapper.insert(conv);
        }
        return buildSingleVO(conv, userId, rel.getRemark());
    }

    @Override
    @Transactional
    public void markRead(Long userId, Long conversationId) {
        Conversation conv = requireConversation(conversationId);
        requireParticipant(conv, userId);
        boolean isOwner = userId.equals(conv.getOwnerId());
        Message latest = messageMapper.selectOne(
                new LambdaQueryWrapper<Message>()
                        .eq(Message::getConversationId, conversationId)
                        .orderByDesc(Message::getId)
                        .last("LIMIT 1")
        );
        if (latest == null) {
            return;
        }
        Long cursor = isOwner ? conv.getOwnerLastReadMsgId() : conv.getPeerLastReadMsgId();
        if (cursor != null && latest.getId().longValue() == cursor.longValue()) {
            return;
        }

        LambdaUpdateWrapper<Conversation> wrapper = new LambdaUpdateWrapper<Conversation>()
                .eq(Conversation::getId, conversationId);
        if (isOwner) {
            wrapper.set(Conversation::getOwnerLastReadMsgId, latest.getId());
        } else {
            wrapper.set(Conversation::getPeerLastReadMsgId, latest.getId());
        }
        conversationMapper.update(null, wrapper);

        JSONObject payload = new JSONObject();
        payload.set("type", "read");
        payload.set("conversationId", conversationId);
        payload.set("userId", userId);
        payload.set("lastReadMsgId", latest.getId());
        chatWebSocketHandler.pushToConversation(conversationId, payload);
    }

    @Override
    @Transactional
    public void updateSetting(Long userId, Long conversationId, ConversationSettingDTO dto) {
        Conversation conv = requireConversation(conversationId);
        requireParticipant(conv, userId);
        if (dto == null) {
            return;
        }
        ConversationSetting setting = getOrCreateSetting(conversationId, userId);
        boolean changed = false;
        if (dto.getPinned() != null) {
            setting.setPinned(dto.getPinned() ? 1 : 0);
            changed = true;
        }
        if (dto.getMuted() != null) {
            setting.setMuted(dto.getMuted() ? 1 : 0);
            changed = true;
        }
        if (changed) {
            conversationSettingMapper.updateById(setting);
        }
    }

    @Override
    @Transactional
    public void clearHistory(Long userId, Long conversationId) {
        Conversation conv = requireConversation(conversationId);
        requireParticipant(conv, userId);
        Message latest = messageMapper.selectOne(
                new LambdaQueryWrapper<Message>()
                        .eq(Message::getConversationId, conversationId)
                        .orderByDesc(Message::getId)
                        .last("LIMIT 1")
        );
        long latestId = latest != null ? latest.getId() : 0L;
        ConversationSetting setting = getOrCreateSetting(conversationId, userId);
        long oldCleared = setting.getClearedBeforeMsgId() != null ? setting.getClearedBeforeMsgId() : 0L;
        setting.setClearedBeforeMsgId(Math.max(oldCleared, latestId));
        conversationSettingMapper.updateById(setting);

        if (latestId > 0) {
            boolean isOwner = userId.equals(conv.getOwnerId());
            Long cursor = isOwner ? conv.getOwnerLastReadMsgId() : conv.getPeerLastReadMsgId();
            if (cursor == null || cursor < latestId) {
                LambdaUpdateWrapper<Conversation> wrapper = new LambdaUpdateWrapper<Conversation>()
                        .eq(Conversation::getId, conversationId);
                if (isOwner) {
                    wrapper.set(Conversation::getOwnerLastReadMsgId, latestId);
                } else {
                    wrapper.set(Conversation::getPeerLastReadMsgId, latestId);
                }
                conversationMapper.update(null, wrapper);
                JSONObject payload = new JSONObject();
                payload.set("type", "read");
                payload.set("conversationId", conversationId);
                payload.set("userId", userId);
                payload.set("lastReadMsgId", latestId);
                chatWebSocketHandler.pushToConversation(conversationId, payload);
            }
        }
    }

    private ConversationVO buildSingleVO(Conversation conv, Long viewerId, String remark) {
        Long peerId = viewerId.equals(conv.getOwnerId()) ? conv.getPeerId() : conv.getOwnerId();
        User peer = peerId != null ? userMapper.selectById(peerId) : null;
        ConversationSetting setting = getSetting(conv.getId(), viewerId);
        boolean viewerIsOwner = viewerId.equals(conv.getOwnerId());
        long myRead = viewerIsOwner
                ? (conv.getOwnerLastReadMsgId() != null ? conv.getOwnerLastReadMsgId() : 0L)
                : (conv.getPeerLastReadMsgId() != null ? conv.getPeerLastReadMsgId() : 0L);
        long cleared = setting != null && setting.getClearedBeforeMsgId() != null ? setting.getClearedBeforeMsgId() : 0L;
        long cursor = Math.max(myRead, cleared);
        Long unread = messageMapper.selectCount(
                new LambdaQueryWrapper<Message>()
                        .eq(Message::getConversationId, conv.getId())
                        .ne(Message::getSenderId, viewerId)
                        .gt(Message::getId, cursor)
        );
        return toVO(conv, viewerId, peer, unread != null ? unread : 0L, setting, remark);
    }

    private ConversationVO toVO(Conversation conv, Long viewerId, User peer, long unreadCount,
                                ConversationSetting setting, String remark) {
        Long peerId = viewerId.equals(conv.getOwnerId()) ? conv.getPeerId() : conv.getOwnerId();
        boolean viewerIsOwner = viewerId.equals(conv.getOwnerId());
        Long ownerRead = conv.getOwnerLastReadMsgId() != null ? conv.getOwnerLastReadMsgId() : 0L;
        Long peerRead = conv.getPeerLastReadMsgId() != null ? conv.getPeerLastReadMsgId() : 0L;
        Long otherRead = viewerIsOwner ? peerRead : ownerRead;
        long maxReadable = conv.getLastMsgId() != null ? conv.getLastMsgId() : 0L;
        if (otherRead > maxReadable) {
            otherRead = maxReadable;
        }

        ConversationVO vo = new ConversationVO();
        vo.setId(conv.getId());
        vo.setType(conv.getType());
        vo.setOwnerId(peerId);
        vo.setOwnerNickname(peer != null ? peer.getNickname() : null);
        vo.setOwnerRemark(StrUtil.isNotBlank(remark) ? remark : null);
        vo.setOwnerAvatarUrl(peer != null ? peer.getAvatarUrl() : null);

        long cleared = setting != null && setting.getClearedBeforeMsgId() != null ? setting.getClearedBeforeMsgId() : 0L;
        long lastMsgId = conv.getLastMsgId() != null ? conv.getLastMsgId() : 0L;
        vo.setLastMsgId(conv.getLastMsgId());
        vo.setLastMsgPreview(lastMsgId > 0 && lastMsgId <= cleared ? "" : conv.getLastMsgPreview());
        vo.setLastMsgTime(conv.getLastMsgTime() != null ? conv.getLastMsgTime().toString() : null);
        vo.setUnreadCount((int) Math.min(unreadCount, Integer.MAX_VALUE));
        vo.setPeerLastReadMsgId(otherRead);
        vo.setPinned(setting != null && setting.getPinned() != null && setting.getPinned() == 1);
        vo.setMuted(setting != null && setting.getMuted() != null && setting.getMuted() == 1);
        vo.setPeerOnline(peerId != null && chatWebSocketHandler.isOnline(peerId));
        vo.setPeerLastSeenAt(peer != null && peer.getLastSeenAt() != null ? peer.getLastSeenAt().toString() : null);
        return vo;
    }

    private Conversation requireConversation(Long conversationId) {
        if (conversationId == null) {
            throw new BizException("会话不存在");
        }
        Conversation conv = conversationMapper.selectById(conversationId);
        if (conv == null) {
            throw new BizException("会话不存在");
        }
        return conv;
    }

    private void requireParticipant(Conversation conv, Long userId) {
        if (!userId.equals(conv.getOwnerId()) && !userId.equals(conv.getPeerId())) {
            throw new BizException(403, "无权访问该会话");
        }
    }

    private ConversationSetting getSetting(Long conversationId, Long userId) {
        return conversationSettingMapper.selectOne(
                new LambdaQueryWrapper<ConversationSetting>()
                        .eq(ConversationSetting::getConversationId, conversationId)
                        .eq(ConversationSetting::getUserId, userId)
                        .last("LIMIT 1")
        );
    }

    private ConversationSetting getOrCreateSetting(Long conversationId, Long userId) {
        ConversationSetting setting = getSetting(conversationId, userId);
        if (setting == null) {
            setting = new ConversationSetting();
            setting.setConversationId(conversationId);
            setting.setUserId(userId);
            setting.setPinned(0);
            setting.setMuted(0);
            setting.setClearedBeforeMsgId(0L);
            conversationSettingMapper.insert(setting);
        }
        return setting;
    }

    private boolean isBlocked(Long blockerId, Long blockedId) {
        Long count = userBlockMapper.selectCount(
                new LambdaQueryWrapper<UserBlock>()
                        .eq(UserBlock::getUserId, blockerId)
                        .eq(UserBlock::getBlockedUserId, blockedId)
        );
        return count != null && count > 0;
    }
}
