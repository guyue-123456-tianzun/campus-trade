package com.campus.trade.module.chat.session;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 在线 WebSocket 会话管理（单机，spec §13.1）：
 * - ConcurrentHashMap<Long, Set<WebSocketSession>>；一个用户多端 → Set；
 * - 每个 session 用 ConcurrentWebSocketSessionDecorator 包装（单 session 并发写保护）；
 * - 移除时 Set 空则删 key；推送前判 isOpen()，失败捕获并清理；
 * - kick(userId) 关闭该用户全部连接（封禁使用，D23）。
 */
@Slf4j
@Component
public class SessionManager {

    private static final int SEND_TIME_LIMIT_MS = 5000;
    private static final int BUFFER_SIZE_LIMIT = 64 * 1024;

    private final Map<Long, Set<WebSocketSession>> online = new ConcurrentHashMap<>();
    private final Map<String, WebSocketSession> sessionById = new ConcurrentHashMap<>();
    private final Map<String, Long> ownerBySessionId = new ConcurrentHashMap<>();

    public void register(Long userId, WebSocketSession rawSession) {
        WebSocketSession decorated = new ConcurrentWebSocketSessionDecorator(rawSession, SEND_TIME_LIMIT_MS, BUFFER_SIZE_LIMIT);
        online.computeIfAbsent(userId, k -> ConcurrentHashMap.newKeySet()).add(decorated);
        sessionById.put(decorated.getId(), decorated);
        ownerBySessionId.put(decorated.getId(), userId);
    }

    public void unregister(WebSocketSession session) {
        if (session != null) {
            removeBySessionId(session.getId());
        }
    }

    /** JSR-356 端点直接按 sessionId 注销 */
    public void unregister(String sessionId) {
        if (sessionId != null) {
            removeBySessionId(sessionId);
        }
    }

    public boolean isOnline(Long userId) {
        Set<WebSocketSession> sessions = online.get(userId);
        return sessions != null && !sessions.isEmpty();
    }

    /**
     * 向某用户的全部在线连接推送文本帧；失败/已关闭的会话被移除。
     */
    public void sendToUser(Long userId, String text) {
        if (userId == null || text == null) {
            return;
        }
        Set<WebSocketSession> sessions = online.get(userId);
        if (sessions == null || sessions.isEmpty()) {
            return;
        }
        TextMessage message = new TextMessage(text);
        for (WebSocketSession session : sessions) {
            try {
                if (!session.isOpen()) {
                    removeSession(userId, session);
                    continue;
                }
                session.sendMessage(message);
            } catch (Exception e) {
                log.warn("推送消息失败 userId={} sessionId={}: {}", userId, session.getId(), e.getMessage());
                removeSession(userId, session);
                try {
                    session.close();
                } catch (Exception ignored) {
                    // 会话已不可用
                }
            }
        }
    }

    /**
     * 踢掉某用户的全部在线连接（封禁时调用）。
     */
    public void kick(Long userId) {
        if (userId == null) {
            return;
        }
        Set<WebSocketSession> sessions = online.remove(userId);
        if (sessions == null) {
            return;
        }
        for (WebSocketSession session : sessions) {
            sessionById.remove(session.getId());
            ownerBySessionId.remove(session.getId());
            try {
                if (session.isOpen()) {
                    session.close(CloseStatus.POLICY_VIOLATION);
                }
            } catch (Exception e) {
                log.warn("关闭 WebSocket 会话失败 userId={} sessionId={}", userId, session.getId(), e);
            }
        }
    }

    private void removeSession(Long userId, WebSocketSession session) {
        sessionById.remove(session.getId());
        ownerBySessionId.remove(session.getId());
        online.computeIfPresent(userId, (k, set) -> {
            set.remove(session);
            return set.isEmpty() ? null : set;
        });
    }

    private void removeBySessionId(String sessionId) {
        WebSocketSession decorated = sessionById.remove(sessionId);
        Long userId = ownerBySessionId.remove(sessionId);
        if (decorated == null || userId == null) {
            return;
        }
        online.computeIfPresent(userId, (k, set) -> {
            set.remove(decorated);
            return set.isEmpty() ? null : set;
        });
    }
}
