package com.campus.trade.module.chat.ws;

import com.campus.trade.common.exception.BizException;
import com.campus.trade.common.result.ErrorCode;
import com.campus.trade.common.util.JwtUtil;
import com.campus.trade.common.util.SpringContextHolder;
import com.campus.trade.module.chat.dto.ChatMessagePageVO;
import com.campus.trade.module.chat.dto.ChatMessageVO;
import com.campus.trade.module.chat.dto.ChatReadResult;
import com.campus.trade.module.chat.dto.ChatSendRequest;
import com.campus.trade.module.chat.service.ChatService;
import com.campus.trade.module.chat.session.SessionManager;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.websocket.CloseReason;
import jakarta.websocket.Endpoint;
import jakarta.websocket.EndpointConfig;
import jakarta.websocket.Session;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.socket.adapter.standard.StandardWebSocketSession;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 原生 WebSocket 端点（/ws/chat?token=...，spec §13.2–§13.5）。
 * 端点只做「解析帧 → 调 Service → 回帧」，所有校验/落库/推送都在 ChatService；
 * 无状态（容器可能复用同一实例处理多个连接），依赖通过 SpringContextHolder 获取。
 * 服务端 → 客户端所有帧都经 SessionManager.sendToUser 发送（装饰器保证并发写安全）。
 */
@Slf4j
public class ChatEndpoint extends Endpoint {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public void onOpen(Session session, EndpointConfig config) {
        Long userId = resolveUserId(session);
        if (userId == null) {
            try {
                session.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "unauthorized"));
            } catch (IOException ignored) {
                // 忽略
            }
            return;
        }
        session.getUserProperties().put("userId", userId);
        session.addMessageHandler(String.class, message -> onText(userId, message));
        // 适配为 Spring WebSocketSession，交给 SessionManager 用 ConcurrentWebSocketSessionDecorator 包装
        StandardWebSocketSession springSession = new StandardWebSocketSession(null, new HashMap<>(), null, null);
        springSession.initializeNativeSession(session);
        SpringContextHolder.getBean(SessionManager.class).register(userId, springSession);
        log.info("WebSocket 连接建立 userId={} sessionId={}", userId, session.getId());
    }

    @Override
    public void onClose(Session session, CloseReason closeReason) {
        try {
            SpringContextHolder.getBean(SessionManager.class).unregister(session.getId());
        } catch (Exception ignored) {
            // 上下文未就绪时忽略
        }
        log.info("WebSocket 连接关闭 sessionId={} code={}", session.getId(), closeReason.getCloseCode());
    }

    @Override
    public void onError(Session session, Throwable thr) {
        log.warn("WebSocket 异常 sessionId={}: {}", session.getId(), thr == null ? "null" : thr.getMessage());
        try {
            SpringContextHolder.getBean(SessionManager.class).unregister(session.getId());
        } catch (Exception ignored) {
            // 忽略
        }
    }

    private Long resolveUserId(Session session) {
        try {
            String token = WsQueryUtil.extractToken(session.getQueryString());
            if (token == null) {
                return null;
            }
            return SpringContextHolder.getBean(JwtUtil.class).parse(token).getUserId();
        } catch (Exception e) {
            return null;
        }
    }

    private void onText(Long userId, String text) {
        SessionManager sessionManager = SpringContextHolder.getBean(SessionManager.class);
        ObjectMapper objectMapper = SpringContextHolder.getBean(ObjectMapper.class);
        JsonNode node;
        try {
            node = objectMapper.readTree(text);
        } catch (Exception e) {
            sendError(userId, ErrorCode.PARAM_INVALID.getCode(), "消息格式错误", null, objectMapper, sessionManager);
            return;
        }
        if (node == null || !node.isObject() || !node.hasNonNull("type")) {
            sendError(userId, ErrorCode.PARAM_INVALID.getCode(), "消息格式错误", null, objectMapper, sessionManager);
            return;
        }
        String type = node.get("type").asText();
        try {
            switch (type) {
                case "PING" -> sessionManager.sendToUser(userId, "{\"type\":\"PONG\"}");
                case "TEXT" -> handleTextFrame(userId, node, objectMapper, sessionManager);
                case "READ" -> handleReadFrame(userId, node, objectMapper, sessionManager);
                case "SYNC" -> handleSyncFrame(userId, node, objectMapper, sessionManager);
                default -> sendError(userId, ErrorCode.PARAM_INVALID.getCode(), "未知消息类型", null, objectMapper, sessionManager);
            }
        } catch (Exception e) {
            log.error("处理 WebSocket 帧异常 userId={} type={}", userId, type, e);
            sendError(userId, ErrorCode.SYSTEM_BUSY.getCode(), "系统繁忙，请稍后重试", null, objectMapper, sessionManager);
        }
    }

    private void handleTextFrame(Long userId, JsonNode node, ObjectMapper om, SessionManager sm) throws Exception {
        ChatSendRequest req = new ChatSendRequest();
        req.setToUserId(node.hasNonNull("toUserId") ? node.get("toUserId").asLong() : null);
        req.setItemId(node.hasNonNull("itemId") ? node.get("itemId").asLong() : null);
        req.setContent(node.hasNonNull("content") ? node.get("content").asText() : null);
        req.setClientMsgId(node.hasNonNull("clientMsgId") ? node.get("clientMsgId").asText() : null);
        String clientMsgId = req.getClientMsgId();
        try {
            ChatMessageVO vo = chatService().send(userId, req);
            Map<String, Object> ack = new LinkedHashMap<>();
            ack.put("type", "ACK");
            ack.put("clientMsgId", vo.clientMsgId());
            ack.put("msgId", vo.id());
            ack.put("seq", vo.id());
            ack.put("time", vo.createdAt() == null ? null : vo.createdAt().format(FMT));
            sm.sendToUser(userId, om.writeValueAsString(ack));
        } catch (BizException e) {
            sendError(userId, e.getCode(), e.getMessage(), clientMsgId, om, sm);
        }
    }

    private void handleReadFrame(Long userId, JsonNode node, ObjectMapper om, SessionManager sm) throws Exception {
        Long sessionId = node.hasNonNull("sessionId") ? node.get("sessionId").asLong() : 0L;
        Long lastMsgId = node.hasNonNull("lastMsgId") ? node.get("lastMsgId").asLong() : 0L;
        try {
            ChatReadResult result = chatService().markRead(userId, sessionId, lastMsgId);
            Map<String, Object> ack = new LinkedHashMap<>();
            ack.put("type", "READ_ACK");
            ack.put("sessionId", result.sessionId());
            ack.put("unread", result.unread());
            sm.sendToUser(userId, om.writeValueAsString(ack));
        } catch (BizException e) {
            sendError(userId, e.getCode(), e.getMessage(), null, om, sm);
        }
    }

    private void handleSyncFrame(Long userId, JsonNode node, ObjectMapper om, SessionManager sm) throws Exception {
        Long sessionId = node.hasNonNull("sessionId") ? node.get("sessionId").asLong() : 0L;
        Long sinceId = node.hasNonNull("sinceId") ? node.get("sinceId").asLong() : 0L;
        try {
            ChatMessagePageVO page = chatService().sync(userId, sessionId, sinceId);
            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("type", "SYNC_RESP");
            resp.put("sessionId", sessionId);
            resp.put("messages", page.list());
            resp.put("hasMore", page.hasMore());
            sm.sendToUser(userId, om.writeValueAsString(resp));
        } catch (BizException e) {
            sendError(userId, e.getCode(), e.getMessage(), null, om, sm);
        }
    }

    private void sendError(Long userId, int code, String message, String clientMsgId,
                           ObjectMapper om, SessionManager sm) {
        try {
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("type", "ERROR");
            err.put("code", code);
            err.put("message", message);
            if (clientMsgId != null) {
                err.put("clientMsgId", clientMsgId);
            }
            sm.sendToUser(userId, om.writeValueAsString(err));
        } catch (Exception e) {
            log.warn("发送 WebSocket ERROR 帧失败: {}", e.getMessage());
        }
    }

    private ChatService chatService() {
        return SpringContextHolder.getBean(ChatService.class);
    }
}
