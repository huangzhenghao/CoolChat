package com.coolchat.ws;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.coolchat.dto.RecallDTO;
import com.coolchat.dto.SendMsgDTO;
import com.coolchat.entity.Conversation;
import com.coolchat.entity.FriendRelation;
import com.coolchat.entity.User;
import com.coolchat.exception.BizException;
import com.coolchat.mapper.ConversationMapper;
import com.coolchat.mapper.FriendRelationMapper;
import com.coolchat.mapper.UserMapper;
import com.coolchat.service.MessageService;
import com.coolchat.util.JwtUtil;
import com.coolchat.vo.MessageVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Slf4j
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private static final Map<String, Set<WebSocketSession>> SESSIONS = new ConcurrentHashMap<>();

    private final MessageService messageService;
    private final ConversationMapper conversationMapper;
    private final UserMapper userMapper;
    private final FriendRelationMapper friendRelationMapper;

    public ChatWebSocketHandler(MessageService messageService,
                                ConversationMapper conversationMapper,
                                UserMapper userMapper,
                                FriendRelationMapper friendRelationMapper) {
        this.messageService = messageService;
        this.conversationMapper = conversationMapper;
        this.userMapper = userMapper;
        this.friendRelationMapper = friendRelationMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Object tokenObj = session.getAttributes().get("token");
        String token = tokenObj != null ? tokenObj.toString() : null;
        if (token == null) {
            closeAndLog(session, "缺少 token");
            return;
        }

        Long userId;
        try {
            userId = JwtUtil.parseUserId(token);
        } catch (Exception e) {
            closeAndLog(session, "token 无效");
            return;
        }

        session.getAttributes().put("userId", userId);
        Set<WebSocketSession> sessions = SESSIONS.computeIfAbsent(String.valueOf(userId), k -> ConcurrentHashMap.newKeySet());
        sessions.add(session);
        if (sessions.size() == 1) {
            broadcastPresence(userId, true, null);
        }
        log.info("WebSocket connected: userId={}", userId);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage textMsg) {
        String payload = textMsg.getPayload();
        log.info("Received: {}", payload);

        cn.hutool.json.JSONObject json;
        try {
            json = JSONUtil.parseObj(payload);
        } catch (Exception e) {
            log.warn("Invalid JSON: {}", payload);
            return;
        }

        String type = json.getStr("type");
        if (type == null) return;

        Object userIdObj = session.getAttributes().get("userId");
        if (userIdObj == null) return;
        Long userId = Long.valueOf(userIdObj.toString());

        String clientMsgId = json.getStr("clientMsgId");
        try {
            switch (type) {
                case "ping":
                    pushToUser(userId.toString(), "{\"type\":\"pong\"}");
                    break;
                case "msg": {
                    SendMsgDTO dto = new SendMsgDTO();
                    dto.setConversationId(json.getLong("conversationId"));
                    dto.setContent(json.getStr("content"));
                    dto.setContentType(json.getInt("contentType", 1));
                    dto.setDuration(json.getInt("duration"));
                    dto.setClientMsgId(clientMsgId);
                    dto.setReplyToId(json.getLong("replyToId"));
                    MessageVO vo = messageService.send(userId, dto);
                    JSONObject push = JSONUtil.parseObj(JSONUtil.toJsonStr(vo));
                    push.set("type", "msg");
                    pushToConversation(vo.getConversationId(), push);
                    if (clientMsgId != null) {
                        JSONObject ack = new JSONObject();
                        ack.set("type", "ack");
                        ack.set("clientMsgId", clientMsgId);
                        ack.set("msgId", vo.getId());
                        ack.set("conversationId", vo.getConversationId());
                        ack.set("status", "ok");
                        pushToUser(userId.toString(), ack);
                    }
                    break;
                }
                case "recall": {
                    RecallDTO recall = new RecallDTO();
                    recall.setMsgId(json.getLong("msgId"));
                    MessageVO vo = messageService.recall(userId, recall);
                    JSONObject push = new JSONObject();
                    push.set("type", "recall");
                    push.set("msgId", vo.getId());
                    push.set("conversationId", vo.getConversationId());
                    pushToConversation(vo.getConversationId(), push);
                    break;
                }
                case "typing": {
                    Long convId = json.getLong("conversationId");
                    if (convId != null) {
                        Conversation conv = conversationMapper.selectById(convId);
                        Long otherId = null;
                        if (conv != null) {
                            if (userId.equals(conv.getOwnerId())) {
                                otherId = conv.getPeerId();
                            } else if (userId.equals(conv.getPeerId())) {
                                otherId = conv.getOwnerId();
                            }
                        }
                        if (otherId != null) {
                            JSONObject push = new JSONObject();
                            push.set("type", "typing");
                            push.set("conversationId", convId);
                            push.set("userId", userId);
                            pushToUser(otherId.toString(), push);
                        }
                    }
                    break;
                }
                default:
                    log.warn("Unknown ws type: {}", type);
            }
        } catch (BizException e) {
            pushToUser(userId.toString(), errorFrame(e.getMessage(), clientMsgId));
        } catch (Exception e) {
            log.error("Handle ws message failed", e);
            pushToUser(userId.toString(), errorFrame("服务器内部错误", clientMsgId));
        }
    }

    public void pushToConversation(Long conversationId, Object payload) {
        if (conversationId == null) return;
        Conversation conv = conversationMapper.selectById(conversationId);
        if (conv == null) return;
        Set<Long> userIds = new HashSet<>();
        if (conv.getOwnerId() != null) userIds.add(conv.getOwnerId());
        if (conv.getPeerId() != null) userIds.add(conv.getPeerId());
        for (Long uid : userIds) {
            pushToUser(String.valueOf(uid), payload);
        }
    }

    private String errorFrame(String message, String clientMsgId) {
        JSONObject obj = new JSONObject();
        obj.set("type", "error");
        obj.set("message", message);
        if (clientMsgId != null) {
            obj.set("clientMsgId", clientMsgId);
        }
        return JSONUtil.toJsonStr(obj);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.error("WebSocket transport error", exception);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus closeStatus) {
        Object userIdObj = session.getAttributes().get("userId");
        if (userIdObj != null) {
            String uid = userIdObj.toString();
            Set<WebSocketSession> sessions = SESSIONS.get(uid);
            if (sessions != null) {
                sessions.remove(session);
                if (sessions.isEmpty()) {
                    SESSIONS.remove(uid, sessions);
                    try {
                        Long userId = Long.valueOf(uid);
                        LocalDateTime now = LocalDateTime.now();
                        User update = new User();
                        update.setId(userId);
                        update.setLastSeenAt(now);
                        userMapper.updateById(update);
                        broadcastPresence(userId, false, now.toString());
                    } catch (Exception e) {
                        log.warn("Update last seen failed for user {}: {}", uid, e.getMessage());
                    }
                }
            }
        }
        log.info("WebSocket closed: {}, status: {}", session.getId(), closeStatus);
    }

    public boolean isOnline(Long userId) {
        if (userId == null) return false;
        Set<WebSocketSession> sessions = SESSIONS.get(String.valueOf(userId));
        return sessions != null && !sessions.isEmpty();
    }

    private void broadcastPresence(Long userId, boolean online, String lastSeenAt) {
        try {
            List<FriendRelation> relations = friendRelationMapper.selectList(
                    new LambdaQueryWrapper<FriendRelation>()
                            .eq(FriendRelation::getUserId, userId)
                            .eq(FriendRelation::getStatus, 2)
            );
            if (relations.isEmpty()) return;
            JSONObject payload = new JSONObject();
            payload.set("type", "presence");
            payload.set("userId", userId);
            payload.set("online", online);
            if (lastSeenAt != null) {
                payload.set("lastSeenAt", lastSeenAt);
            }
            for (FriendRelation rel : relations) {
                if (rel.getFriendId() != null) {
                    pushToUser(String.valueOf(rel.getFriendId()), payload);
                }
            }
        } catch (Exception e) {
            log.warn("Broadcast presence failed for user {}: {}", userId, e.getMessage());
        }
    }

    @Override
    public boolean supportsPartialMessages() {
        return false;
    }

    public void pushToUser(String userId, Object payload) {
        Set<WebSocketSession> sessions = SESSIONS.get(userId);
        if (sessions == null || sessions.isEmpty()) return;
        String text = payload instanceof String ? (String) payload : payload.toString();
        for (WebSocketSession session : sessions) {
            if (!session.isOpen()) continue;
            try {
                synchronized (session) {
                    session.sendMessage(new TextMessage(text));
                }
            } catch (IOException e) {
                log.error("Failed to push message to user {}", userId, e);
            }
        }
    }

    private void closeAndLog(WebSocketSession session, String reason) {
        log.info("Closing WebSocket {}: {}", session.getId(), reason);
        try {
            session.close(CloseStatus.NOT_ACCEPTABLE);
        } catch (IOException e) {
            log.error("Failed to close session", e);
        }
    }
}
