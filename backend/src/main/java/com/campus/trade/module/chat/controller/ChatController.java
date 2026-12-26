package com.campus.trade.module.chat.controller;

import com.campus.trade.common.result.Result;
import com.campus.trade.module.chat.dto.ChatMessagePageVO;
import com.campus.trade.module.chat.dto.ChatMessageVO;
import com.campus.trade.module.chat.dto.ChatReadRequest;
import com.campus.trade.module.chat.dto.ChatReadResult;
import com.campus.trade.module.chat.dto.ChatSendRequest;
import com.campus.trade.module.chat.dto.ChatSessionCreateRequest;
import com.campus.trade.module.chat.dto.ChatSessionVO;
import com.campus.trade.module.chat.service.ChatService;
import com.campus.trade.security.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "即时通讯")
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @Operation(summary = "我的会话列表（最后一条 + 我的未读数）")
    @GetMapping("/sessions")
    public Result<List<ChatSessionVO>> sessions() {
        return Result.ok(chatService.listSessions(UserContext.getUserId()));
    }

    @Operation(summary = "发起会话（user_a<user_b；新建时自动发商品卡片 type=3）")
    @PostMapping("/sessions")
    public Result<ChatSessionVO> openSession(@RequestBody @Valid ChatSessionCreateRequest request) {
        return Result.ok(chatService.openSession(UserContext.getUserId(), request));
    }

    @Operation(summary = "历史消息 lastId 分页（降序） / sinceId 增量（升序）")
    @GetMapping("/sessions/{id}/messages")
    public Result<ChatMessagePageVO> messages(@PathVariable Long id,
                                              @RequestParam(required = false) Long lastId,
                                              @RequestParam(required = false) Long sinceId,
                                              @RequestParam(required = false, defaultValue = "20") Integer size) {
        return Result.ok(chatService.listMessages(UserContext.getUserId(), id, lastId, sinceId, size));
    }

    @Operation(summary = "标记已读并精确清零未读（body: lastMsgId）")
    @PutMapping("/sessions/{id}/read")
    public Result<Map<String, Object>> read(@PathVariable Long id, @RequestBody @Valid ChatReadRequest request) {
        ChatReadResult result = chatService.markRead(UserContext.getUserId(), id, request.getLastMsgId());
        return Result.ok(Map.of("sessionId", result.sessionId(), "unread", result.unread()));
    }

    @Operation(summary = "总未读数（导航栏红点）")
    @GetMapping("/unread-count")
    public Result<Map<String, Object>> unreadCount() {
        return Result.ok(Map.of("unread", chatService.unreadCount(UserContext.getUserId())));
    }

    @Operation(summary = "HTTP 兜底发送（WS 断开时降级；与 WS 走同一 Service）")
    @PostMapping("/messages")
    public Result<ChatMessageVO> send(@RequestBody @Valid ChatSendRequest request) {
        return Result.ok(chatService.send(UserContext.getUserId(), request));
    }
}
