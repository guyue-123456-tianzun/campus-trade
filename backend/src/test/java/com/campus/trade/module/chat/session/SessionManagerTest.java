package com.campus.trade.module.chat.session;

import org.junit.jupiter.api.Test;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SessionManagerTest {

    private WebSocketSession mockSession(String id) {
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getId()).thenReturn(id);
        when(session.isOpen()).thenReturn(true);
        return session;
    }

    @Test
    void registerSendAndKickShouldCloseAllConnectionsOfUser() throws Exception {
        SessionManager manager = new SessionManager();
        WebSocketSession raw1 = mockSession("s1");
        WebSocketSession raw2 = mockSession("s2");

        manager.register(1L, raw1);
        manager.register(1L, raw2);
        assertTrue(manager.isOnline(1L));

        manager.sendToUser(1L, "{\"type\":\"PONG\"}");
        verify(raw1, times(1)).sendMessage(any(TextMessage.class));
        verify(raw2, times(1)).sendMessage(any(TextMessage.class));

        manager.kick(1L);
        assertFalse(manager.isOnline(1L));
        verify(raw1).close(CloseStatus.POLICY_VIOLATION);
        verify(raw2).close(CloseStatus.POLICY_VIOLATION);
    }

    @Test
    void unregisterShouldRemoveOnlyThatSessionAndCleanEmptySet() {
        SessionManager manager = new SessionManager();
        WebSocketSession raw1 = mockSession("s1");
        WebSocketSession raw2 = mockSession("s2");

        manager.register(7L, raw1);
        manager.register(7L, raw2);
        manager.unregister(raw1);
        assertTrue(manager.isOnline(7L));

        manager.unregister(raw2);
        assertFalse(manager.isOnline(7L));
    }

    @Test
    void closedSessionShouldBeCleanedOnSend() {
        SessionManager manager = new SessionManager();
        WebSocketSession raw = mockSession("s1");
        manager.register(9L, raw);
        when(raw.isOpen()).thenReturn(false);

        manager.sendToUser(9L, "x");
        assertFalse(manager.isOnline(9L));
        try {
            verify(raw, never()).sendMessage(any(TextMessage.class));
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void sendToOfflineUserShouldBeNoop() {
        SessionManager manager = new SessionManager();
        manager.sendToUser(404L, "x");
        assertFalse(manager.isOnline(404L));
    }
}
