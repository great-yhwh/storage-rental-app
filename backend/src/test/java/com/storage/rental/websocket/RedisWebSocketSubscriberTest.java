package com.storage.rental.websocket;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import io.qameta.allure.*;

@Epic("WebSocket")
@Feature("RedisWebSocketSubscriber")
@ExtendWith(MockitoExtension.class)
class RedisWebSocketSubscriberTest {

    @Mock private StorageWebSocketHandler handler;
    @InjectMocks private RedisWebSocketSubscriber subscriber;

    @Test
    @Story("Маршрутизация")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("onMessage: broadcast (targetPhone = null) → sendBroadcast")
    void onMessage_broadcast() {
        String json = "{\"type\":\"STORAGE_UPDATE\",\"targetPhone\":null,\"data\":{\"id\":1}}";

        subscriber.onMessage(json);

        verify(handler).sendBroadcast(eq("STORAGE_UPDATE"), any());
        verify(handler, never()).sendToUser(any(), any(), any());
    }

    @Test
    @Story("Маршрутизация")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("onMessage: персональное (targetPhone != null) → sendToUser")
    void onMessage_personal() {
        String json = "{\"type\":\"STATUS\",\"targetPhone\":\"+79991234567\",\"data\":{\"x\":1}}";

        subscriber.onMessage(json);

        verify(handler).sendToUser(eq("+79991234567"), eq("STATUS"), any());
        verify(handler, never()).sendBroadcast(any(), any());
    }

    @Test
    @Story("Ошибки")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("onMessage: невалидный JSON → исключение проглатывается")
    void onMessage_invalidJson_doesNotThrow() {
        subscriber.onMessage("not a json");
        verifyNoInteractions(handler);
    }
}
