package com.coolchat.service;

import com.coolchat.dto.ConversationSettingDTO;
import com.coolchat.vo.ConversationVO;

import java.util.List;

public interface ConversationService {

    List<ConversationVO> listForUser(Long userId);

    ConversationVO getOrCreateSingleChat(Long userId, Long friendId);

    void markRead(Long userId, Long conversationId);

    void updateSetting(Long userId, Long conversationId, ConversationSettingDTO dto);

    void clearHistory(Long userId, Long conversationId);
}
