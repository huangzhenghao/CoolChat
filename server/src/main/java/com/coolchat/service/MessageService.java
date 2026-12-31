package com.coolchat.service;

import com.coolchat.dto.RecallDTO;
import com.coolchat.dto.SendMsgDTO;
import com.coolchat.vo.MessageVO;

import java.util.List;

public interface MessageService {

    List<MessageVO> listByConversation(Long userId, Long conversationId, Long beforeId, int limit);

    List<MessageVO> listAfter(Long userId, Long conversationId, Long afterId, int limit);

    List<MessageVO> listByAnchor(Long userId, Long conversationId, Long anchorId, int limit);

    List<MessageVO> search(Long userId, Long conversationId, String keyword, int limit);

    MessageVO send(Long senderId, SendMsgDTO dto);

    MessageVO recall(Long userId, RecallDTO dto);
}
