package com.coolchat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.coolchat.dto.RecallDTO;
import com.coolchat.dto.SendMsgDTO;
import com.coolchat.entity.Conversation;
import com.coolchat.entity.ConversationSetting;
import com.coolchat.entity.Message;
import com.coolchat.entity.User;
import com.coolchat.exception.BizException;
import com.coolchat.mapper.ConversationMapper;
import com.coolchat.mapper.ConversationSettingMapper;
import com.coolchat.mapper.MessageMapper;
import com.coolchat.mapper.UserMapper;
import com.coolchat.service.MessageService;
import com.coolchat.vo.MessageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private final MessageMapper messageMapper;
    private final ConversationMapper conversationMapper;
    private final ConversationSettingMapper conversationSettingMapper;
    private final UserMapper userMapper;

    @Value("${coolchat.upload-dir:uploads}")
    private String uploadDir;

    @Override
    public List<MessageVO> listByConversation(Long userId, Long conversationId, Long beforeId, int limit) {
        requireParticipant(conversationId, userId);
        long cleared = getClearedBefore(conversationId, userId);
        int size = limit <= 0 ? 50 : Math.min(limit, 100);
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<Message>()
                .eq(Message::getConversationId, conversationId)
                .gt(Message::getId, cleared)
                .orderByDesc(Message::getId)
                .last("LIMIT " + size);
        if (beforeId != null) {
            wrapper.lt(Message::getId, beforeId);
        }
        List<Message> messages = messageMapper.selectList(wrapper);
        return messages.stream().map(MessageVO::from).collect(Collectors.toList());
    }

    @Override
    public List<MessageVO> listAfter(Long userId, Long conversationId, Long afterId, int limit) {
        requireParticipant(conversationId, userId);
        long cleared = getClearedBefore(conversationId, userId);
        long cursor = Math.max(afterId == null ? 0L : afterId, cleared);
        int size = limit <= 0 ? 100 : Math.min(limit, 200);
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<Message>()
                .eq(Message::getConversationId, conversationId)
                .gt(Message::getId, cursor)
                .orderByAsc(Message::getId)
                .last("LIMIT " + size);
        return messageMapper.selectList(wrapper).stream().map(MessageVO::from).collect(Collectors.toList());
    }

    @Override
    public List<MessageVO> listByAnchor(Long userId, Long conversationId, Long anchorId, int limit) {
        requireParticipant(conversationId, userId);
        if (anchorId == null) {
            throw new BizException("定位消息不能为空");
        }
        long cleared = getClearedBefore(conversationId, userId);
        int size = limit <= 0 ? 50 : Math.min(limit, 100);
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<Message>()
                .eq(Message::getConversationId, conversationId)
                .gt(Message::getId, cleared)
                .le(Message::getId, anchorId)
                .orderByDesc(Message::getId)
                .last("LIMIT " + size);
        return messageMapper.selectList(wrapper).stream().map(MessageVO::from).collect(Collectors.toList());
    }

    @Override
    public List<MessageVO> search(Long userId, Long conversationId, String keyword, int limit) {
        requireParticipant(conversationId, userId);
        String kw = keyword == null ? "" : keyword.trim();
        if (kw.isEmpty()) {
            throw new BizException("搜索关键词不能为空");
        }
        long cleared = getClearedBefore(conversationId, userId);
        int size = limit <= 0 ? 50 : Math.min(limit, 50);
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<Message>()
                .eq(Message::getConversationId, conversationId)
                .gt(Message::getId, cleared)
                .ne(Message::getStatus, 2)
                .eq(Message::getContentType, 1)
                .like(Message::getContent, kw)
                .orderByDesc(Message::getId)
                .last("LIMIT " + size);
        return messageMapper.selectList(wrapper).stream().map(MessageVO::from).collect(Collectors.toList());
    }

    private long getClearedBefore(Long conversationId, Long userId) {
        ConversationSetting setting = conversationSettingMapper.selectOne(
                new LambdaQueryWrapper<ConversationSetting>()
                        .eq(ConversationSetting::getConversationId, conversationId)
                        .eq(ConversationSetting::getUserId, userId)
                        .last("LIMIT 1")
        );
        return setting != null && setting.getClearedBeforeMsgId() != null ? setting.getClearedBeforeMsgId() : 0L;
    }

    @Override
    public MessageVO send(Long senderId, SendMsgDTO dto) {
        if (dto.getContentType() == null) {
            dto.setContentType(1);
        }
        if (dto.getContentType() != 1 && dto.getContentType() != 2 && dto.getContentType() != 3) {
            throw new BizException("不支持的消息类型");
        }
        if (dto.getContent() == null || dto.getContent().trim().isEmpty()) {
            throw new BizException("消息内容不能为空");
        }
        if (dto.getContentType() == 2) {
            validateImageContent(dto.getContent());
        }
        if (dto.getContentType() == 3) {
            validateVoiceContent(dto.getContent());
            if (dto.getDuration() == null || dto.getDuration() < 1) {
                throw new BizException("语音时长不合法");
            }
            if (dto.getDuration() > 300) {
                throw new BizException("语音消息不能超过5分钟");
            }
        }
        String clientMsgId = dto.getClientMsgId() == null ? null : dto.getClientMsgId().trim();
        if (clientMsgId != null && clientMsgId.isEmpty()) {
            clientMsgId = null;
        }
        if (clientMsgId != null && clientMsgId.length() > 64) {
            throw new BizException("客户端消息标识过长");
        }
        requireParticipant(dto.getConversationId(), senderId);

        if (clientMsgId != null) {
            Message existing = findByClientMsgId(senderId, clientMsgId);
            if (existing != null) {
                return MessageVO.from(existing);
            }
        }

        Message message = new Message();
        message.setConversationId(dto.getConversationId());
        message.setSenderId(senderId);
        message.setContentType(dto.getContentType());
        message.setContent(dto.getContent());
        message.setDuration(dto.getContentType() == 3 ? dto.getDuration() : null);
        message.setStatus(1);
        message.setClientMsgId(clientMsgId);
        if (dto.getReplyToId() != null) {
            Message replySource = messageMapper.selectById(dto.getReplyToId());
            if (replySource == null || !dto.getConversationId().equals(replySource.getConversationId())) {
                throw new BizException("引用的消息不存在");
            }
            if (replySource.getStatus() != null && replySource.getStatus() == 2) {
                throw new BizException("不能引用已撤回的消息");
            }
            User replyUser = userMapper.selectById(replySource.getSenderId());
            message.setReplyToId(replySource.getId());
            message.setReplyToSenderId(replySource.getSenderId());
            message.setReplyToSenderName(replyUser != null && replyUser.getNickname() != null ? replyUser.getNickname() : "用户");
            message.setReplyToContent(replyPreview(replySource));
        }
        message.setCreatedAt(LocalDateTime.now());
        try {
            messageMapper.insert(message);
        } catch (DuplicateKeyException e) {
            if (clientMsgId != null) {
                Message existing = findByClientMsgId(senderId, clientMsgId);
                if (existing != null) {
                    return MessageVO.from(existing);
                }
            }
            throw e;
        }

        updateConversation(dto.getConversationId(), message);
        return MessageVO.from(message);
    }

    private String replyPreview(Message source) {
        if (source.getContentType() != null && source.getContentType() == 2) {
            return "[图片]";
        }
        if (source.getContentType() != null && source.getContentType() == 3) {
            return "[语音]";
        }
        String text = source.getContent() == null ? "" : source.getContent();
        return text.length() > 100 ? text.substring(0, 100) + "..." : text;
    }

    private void validateImageContent(String content) {
        if (!content.startsWith("/uploads/chat/") || content.contains("..")) {
            throw new BizException("图片地址不合法");
        }
        String filename = content.substring("/uploads/chat/".length());
        if (filename.isEmpty() || filename.contains("/") || filename.contains("\\")) {
            throw new BizException("图片地址不合法");
        }
        Path dir = Paths.get(uploadDir, "chat").toAbsolutePath().normalize();
        Path file = dir.resolve(filename).normalize();
        if (!file.startsWith(dir) || !Files.exists(file)) {
            throw new BizException("图片不存在或已失效");
        }
    }

    private void validateVoiceContent(String content) {
        if (!content.startsWith("/uploads/voice/") || content.contains("..")) {
            throw new BizException("语音地址不合法");
        }
        String filename = content.substring("/uploads/voice/".length());
        if (filename.isEmpty() || filename.contains("/") || filename.contains("\\")) {
            throw new BizException("语音地址不合法");
        }
        Path dir = Paths.get(uploadDir, "voice").toAbsolutePath().normalize();
        Path file = dir.resolve(filename).normalize();
        if (!file.startsWith(dir) || !Files.exists(file)) {
            throw new BizException("语音不存在或已失效");
        }
    }

    private Message findByClientMsgId(Long senderId, String clientMsgId) {
        return messageMapper.selectOne(
                new LambdaQueryWrapper<Message>()
                        .eq(Message::getSenderId, senderId)
                        .eq(Message::getClientMsgId, clientMsgId)
                        .last("LIMIT 1")
        );
    }

    @Override
    public MessageVO recall(Long userId, RecallDTO dto) {
        Message msg = messageMapper.selectById(dto.getMsgId());
        if (msg == null) {
            throw new BizException("消息不存在");
        }
        if (!msg.getSenderId().equals(userId)) {
            throw new BizException("只能撤回自己的消息");
        }
        if (msg.getStatus() != null && msg.getStatus() == 2) {
            throw new BizException("消息已撤回");
        }
        if (msg.getCreatedAt() != null && msg.getCreatedAt().isBefore(LocalDateTime.now().minusMinutes(2))) {
            throw new BizException("超过2分钟的消息不能撤回");
        }

        LambdaUpdateWrapper<Message> wrapper = new LambdaUpdateWrapper<Message>()
                .eq(Message::getId, dto.getMsgId())
                .set(Message::getStatus, 2);
        messageMapper.update(null, wrapper);

        Conversation conv = conversationMapper.selectById(msg.getConversationId());
        if (conv != null && msg.getId().equals(conv.getLastMsgId())) {
            conversationMapper.update(null, new LambdaUpdateWrapper<Conversation>()
                    .eq(Conversation::getId, conv.getId())
                    .set(Conversation::getLastMsgPreview, "消息已撤回"));
        }

        msg.setStatus(2);
        return MessageVO.from(msg);
    }

    private Conversation requireParticipant(Long conversationId, Long userId) {
        if (conversationId == null) {
            throw new BizException("会话不存在");
        }
        Conversation conv = conversationMapper.selectById(conversationId);
        if (conv == null) {
            throw new BizException("会话不存在");
        }
        boolean member = userId.equals(conv.getOwnerId()) || userId.equals(conv.getPeerId());
        if (!member) {
            throw new BizException(403, "无权访问该会话");
        }
        return conv;
    }

    private void updateConversation(Long conversationId, Message message) {
        String preview;
        if (message.getContentType() != null && message.getContentType() == 2) {
            preview = "[图片]";
        } else if (message.getContentType() != null && message.getContentType() == 3) {
            preview = "[语音]";
        } else {
            preview = message.getContent().length() > 50
                    ? message.getContent().substring(0, 50) + "..."
                    : message.getContent();
        }
        LambdaUpdateWrapper<Conversation> wrapper = new LambdaUpdateWrapper<Conversation>()
                .eq(Conversation::getId, conversationId)
                .set(Conversation::getLastMsgId, message.getId())
                .set(Conversation::getLastMsgPreview, preview)
                .set(Conversation::getLastMsgTime, message.getCreatedAt());
        conversationMapper.update(null, wrapper);
    }
}
