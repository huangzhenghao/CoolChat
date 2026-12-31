package com.coolchat.controller;

import com.coolchat.dto.FriendApplyDTO;
import com.coolchat.dto.FriendConfirmDTO;
import com.coolchat.dto.FriendRemarkDTO;
import com.coolchat.service.FriendService;
import com.coolchat.util.Result;
import com.coolchat.vo.FriendVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/friends")
@RequiredArgsConstructor
public class FriendController {

    private final FriendService friendService;

    @GetMapping
    public Result<List<FriendVO>> list(@RequestAttribute("userId") Long userId) {
        return Result.success(friendService.listFriends(userId));
    }

    @PostMapping("/apply")
    public Result<Void> apply(@RequestAttribute("userId") Long userId, @Valid @RequestBody FriendApplyDTO dto) {
        friendService.apply(userId, dto);
        return Result.success();
    }

    @PostMapping("/confirm")
    public Result<Void> confirm(@RequestAttribute("userId") Long userId, @Valid @RequestBody FriendConfirmDTO dto) {
        friendService.confirm(userId, dto);
        return Result.success();
    }

    @PostMapping("/reject")
    public Result<Void> reject(@RequestAttribute("userId") Long userId, @Valid @RequestBody FriendConfirmDTO dto) {
        friendService.reject(userId, dto);
        return Result.success();
    }

    @PostMapping("/delete")
    public Result<Void> deleteFriend(@RequestAttribute("userId") Long userId, @Valid @RequestBody FriendConfirmDTO dto) {
        friendService.deleteFriend(userId, dto);
        return Result.success();
    }

    @PutMapping("/remark")
    public Result<Void> updateRemark(@RequestAttribute("userId") Long userId,
                                     @Valid @RequestBody FriendRemarkDTO dto) {
        friendService.updateRemark(userId, dto);
        return Result.success();
    }

    @PostMapping("/block")
    public Result<Void> block(@RequestAttribute("userId") Long userId,
                              @Valid @RequestBody FriendConfirmDTO dto) {
        friendService.block(userId, dto);
        return Result.success();
    }

    @PostMapping("/unblock")
    public Result<Void> unblock(@RequestAttribute("userId") Long userId,
                                @Valid @RequestBody FriendConfirmDTO dto) {
        friendService.unblock(userId, dto);
        return Result.success();
    }

    @GetMapping("/blocked")
    public Result<List<FriendVO>> blocked(@RequestAttribute("userId") Long userId) {
        return Result.success(friendService.blockedList(userId));
    }

    @GetMapping("/pending")
    public Result<List<FriendVO>> pending(@RequestAttribute("userId") Long userId) {
        return Result.success(friendService.pendingRequests(userId));
    }

    @GetMapping("/search")
    public Result<List<FriendVO>> search(
            @RequestAttribute("userId") Long userId,
            @RequestParam(defaultValue = "") String keyword) {
        return Result.success(friendService.search(keyword, userId));
    }
}
