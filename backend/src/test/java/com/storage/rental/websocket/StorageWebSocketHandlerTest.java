package com.storage.rental.websocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import com.storage.rental.service.RedisSessionService;

import io.qameta.allure.*;

@Epic("WebSocket")
@Feature("StorageWebSocketHandler")
@ExtendWith(MockitoExtension.class)
class StorageWebSocketHandlerTest {

    @Mock private RedisSessionService redisSessionService;
    @InjectMocks private StorageWebSocketHandler handler;

    private WebSocketSession mockSession(String phone, boolean open) {
        WebSocketSession s = mock(WebSocketSession.class);
        Map<String, Object> attrs = new HashMap<>();
        if (phone != null) attrs.put("phone", phone);
        lenient().when(s.getAttributes()).thenReturn(attrs);
        lenient().when(s.isOpen()).thenReturn(open);
        lenient().when(s.getId()).thenReturn("session-" + phone);
        return s;
    }

    @Test
    @Story("Подключение")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("afterConnectionEstablished: с phone → сохраняет сессию и шлёт CONNECTED")
    void afterConnectionEstablished_withPhone() throws Exception {
        WebSocketSession session = mockSession("+79991234567", true);

        handler.afterConnectionEstablished(session);

        verify(redisSessionService).registerSession(eq("+79991234567"), anyString());
        ArgumentCaptor<TextMessage> captor = ArgumentCaptor.forClass(TextMessage.class);
        verify(session).sendMessage(captor.capture());
        assertThat(captor.getValue().getPayload()).contains("CONNECTED");
    }

    @Test
    @Story("Подключение")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("afterConnectionEstablished: без phone → шлёт CONNECTED, но не регистрирует")
    void afterConnectionEstablished_withoutPhone() throws Exception {
        WebSocketSession session = mockSession(null, true);

        handler.afterConnectionEstablished(session);

        verifyNoInteractions(redisSessionService);
        verify(session).sendMessage(any());
    }

    @Test
    @Story("Отключение")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("afterConnectionClosed: с phone → снимает из Redis")
    void afterConnectionClosed_withPhone() {
        WebSocketSession session = mockSession("+79991234567", false);

        handler.afterConnectionClosed(session, CloseStatus.NORMAL);

        verify(redisSessionService).removeSession("+79991234567");
    }

    @Test
    @Story("Отключение")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("afterConnectionClosed: без phone → no-op")
    void afterConnectionClosed_withoutPhone() {
        WebSocketSession session = mockSession(null, false);

        handler.afterConnectionClosed(session, CloseStatus.NORMAL);

        verifyNoInteractions(redisSessionService);
    }

    @Test
    @Story("Broadcast")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("sendBroadcast: рассылает всем локальным сессиям")
    void sendBroadcast_sendsToAllSessions() throws Exception {
        WebSocketSession s1 = mockSession("+79991234567", true);
        WebSocketSession s2 = mockSession("+79997654321", true);
        handler.afterConnectionEstablished(s1);
        handler.afterConnectionEstablished(s2);
        clearInvocations(s1, s2); // <-- вместо reset

        handler.sendBroadcast("STORAGE_UPDATE", Map.of("id", 1));

        verify(s1).sendMessage(any());
        verify(s2).sendMessage(any());
    }

    @Test
    @Story("Персональная доставка")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("sendToUser: отправляет только указанной сессии")
    void sendToUser_onlyToTargetSession() throws Exception {
        WebSocketSession s1 = mockSession("+79991234567", true);
        WebSocketSession s2 = mockSession("+79997654321", true);
        handler.afterConnectionEstablished(s1);
        handler.afterConnectionEstablished(s2);
        clearInvocations(s1, s2);

        handler.sendToUser("+79991234567", "TEST", Map.of());

        verify(s1).sendMessage(any());
        verify(s2, never()).sendMessage(any());
    }

    @Test
    @Story("Персональная доставка")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("sendToUser: сессия не найдена → no-op")
    void sendToUser_notFound_noOp() {
        handler.sendToUser("+79999999999", "TEST", Map.of());
        // no exception
    }

    @Test
    @Story("Персональная доставка")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("sendToUser: сессия закрыта → no-op")
    void sendToUser_closedSession_noOp() throws Exception {
        WebSocketSession s = mockSession("+79991234567", true);
        handler.afterConnectionEstablished(s);
        reset(s);
        when(s.isOpen()).thenReturn(false);

        handler.sendToUser("+79991234567", "TEST", Map.of());

        verify(s, never()).sendMessage(any());
    }

    @Test
    @Story("Ошибки отправки")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("sendRaw: IOException при sendMessage → логируется, не бросает")
    void sendRaw_ioException_doesNotThrow() throws Exception {
        WebSocketSession s = mockSession("+79991234567", true);
        handler.afterConnectionEstablished(s);
        reset(s);
        when(s.isOpen()).thenReturn(true);
        doThrow(new java.io.IOException("broken pipe")).when(s).sendMessage(any());

        // не должно бросать
        handler.sendBroadcast("TEST", Map.of());
    }
}
