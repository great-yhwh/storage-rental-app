package com.storage.rental.config;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.*;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.connection.DefaultMessage;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;

import com.storage.rental.websocket.RedisWebSocketSubscriber;

import io.qameta.allure.*;

@Epic("WebSocket")
@Feature("RedisConfig")
@ExtendWith(MockitoExtension.class)
class RedisConfigTest {

    @Mock private RedisWebSocketSubscriber subscriber;

    @Test
    @Story("MessageListener")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName(
            "messageListener: разбирает JSON-строку из Redis и передаёт в subscriber.onMessage")
    void messageListener_parsesJsonString_andDelegatesToSubscriber() {
        RedisConfig config = new RedisConfig();
        MessageListener listener = config.messageListener(subscriber);

        String json = "{\"type\":\"STORAGE_UPDATE\",\"targetPhone\":null,\"data\":{\"id\":1}}";
        Message message =
                new DefaultMessage(
                        "storage-ws-events".getBytes(StandardCharsets.UTF_8), // channel
                        json.getBytes(StandardCharsets.UTF_8)); // body

        listener.onMessage(message, null);

        verify(subscriber).onMessage(json);
    }

    @Test
    @Story("MessageListener")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("messageListener: персональное сообщение (targetPhone != null) тоже разбирается")
    void messageListener_parsesPersonalMessage() {
        RedisConfig config = new RedisConfig();
        MessageListener listener = config.messageListener(subscriber);

        String json =
                "{\"type\":\"REQUEST_STATUS_CHANGED\",\"targetPhone\":\"+79991234567\","
                        + "\"data\":{\"status\":\"APPROVED\"}}";
        Message message =
                new DefaultMessage(
                        "storage-ws-events".getBytes(StandardCharsets.UTF_8), // channel
                        json.getBytes(StandardCharsets.UTF_8)); // body

        listener.onMessage(message, null);

        verify(subscriber).onMessage(json);
    }

    @Test
    @Story("MessageListener")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("messageListener: кириллица в JSON корректно декодируется из UTF-8")
    void messageListener_utf8CyrillicDecodedCorrectly() {
        RedisConfig config = new RedisConfig();
        MessageListener listener = config.messageListener(subscriber);

        String json = "{\"type\":\"TEST\",\"data\":{\"text\":\"Привет, мир!\"}}";
        Message message =
                new DefaultMessage(
                        "storage-ws-events".getBytes(StandardCharsets.UTF_8), // channel
                        json.getBytes(StandardCharsets.UTF_8)); // body

        assertThatCode(() -> listener.onMessage(message, null)).doesNotThrowAnyException();

        verify(subscriber).onMessage(json);
    }
}
