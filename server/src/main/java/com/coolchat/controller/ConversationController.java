package com.coolchat.controller;

import com.coolchat.dto.ConversationSettingDTO;
import com.coolchat.service.ConversationService;
import com.coolchat.util.Result;
import com.coolchat.vo.ConversationVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/conversations")
@RequiredArgsConstructor
public class ConversationController {

    private final ConversationService conversationService;

    @GetMapping
    public Result<List<ConversationVO>> list(@RequestAttribute("userId") Long userId) {
        return Result.success(conversationService.listForUser(userId));
    }

    @PostMapping("/single")
    public Result<ConversationVO> singleChat(@RequestAttribute("userId") Long userId, @RequestParam Long friendId) {
        return Result.success(conversationService.getOrCreateSingleChat(userId, friendId));
    }

    @PostMapping("/{id}/read")
    public Result<Void> markRead(@RequestAttribute("userId") Long userId, @PathVariable Long id) {
        conversationService.markRead(userId, id);
        return Result.success();
    }

    @PutMapping("/{id}/setting")
    public Result<Void> updateSetting(@RequestAttribute("userId") Long userId,
                                      @PathVariable Long id,
                                      @RequestBody ConversationSettingDTO dto) {
        conversationService.updateSetting(userId, id, dto);
        return Result.success();
    }

    @PostMapping("/{id}/clear")
    public Result<Void> clearHistory(@RequestAttribute("userId") Long userId, @PathVariable Long id) {
        conversationService.clearHistory(userId, id);
        return Result.success();
    }
}
