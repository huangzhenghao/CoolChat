package com.coolchat.controller;

import com.coolchat.dto.RecallDTO;
import com.coolchat.dto.SendMsgDTO;
import com.coolchat.service.MessageService;
import com.coolchat.util.Result;
import com.coolchat.vo.MessageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;

    @GetMapping
    public Result<List<MessageVO>> list(
            @RequestAttribute("userId") Long userId,
            @RequestParam Long convId,
            @RequestParam(required = false) Long before,
            @RequestParam(defaultValue = "50") int limit) {
        List<MessageVO> messages = messageService.listByConversation(userId, convId, before, limit);
        return Result.success(messages);
    }

    @GetMapping("/sync")
    public Result<List<MessageVO>> sync(
            @RequestAttribute("userId") Long userId,
            @RequestParam Long convId,
            @RequestParam Long afterId,
            @RequestParam(defaultValue = "100") int limit) {
        return Result.success(messageService.listAfter(userId, convId, afterId, limit));
    }

    @GetMapping("/search")
    public Result<List<MessageVO>> search(
            @RequestAttribute("userId") Long userId,
            @RequestParam Long convId,
            @RequestParam String keyword,
            @RequestParam(defaultValue = "50") int limit) {
        return Result.success(messageService.search(userId, convId, keyword, limit));
    }

    @GetMapping("/anchor")
    public Result<List<MessageVO>> anchor(
            @RequestAttribute("userId") Long userId,
            @RequestParam Long convId,
            @RequestParam Long msgId,
            @RequestParam(defaultValue = "50") int limit) {
        return Result.success(messageService.listByAnchor(userId, convId, msgId, limit));
    }

    @PostMapping
    public Result<MessageVO> send(
            @RequestAttribute("userId") Long userId,
            @Valid @RequestBody SendMsgDTO dto) {
        MessageVO vo = messageService.send(userId, dto);
        return Result.success(vo);
    }

    @PostMapping("/recall")
    public Result<Void> recall(
            @RequestAttribute("userId") Long userId,
            @RequestBody RecallDTO dto) {
        messageService.recall(userId, dto);
        return Result.success();
    }
}
