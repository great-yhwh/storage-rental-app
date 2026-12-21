package com.storage.rental.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storage.rental.dto.WsMessageDto;

import io.qameta.allure.*;

@Epic("WebSocket")
@Feature("RedisWsPublisher")
@ExtendWith(MockitoExtension.class)
class RedisWsPublisherTest {

    @Mock private RedisTemplate<String, Object> redisTemplate;
    private ChannelTopic topic;
    private RedisWsPublisher publisher;

    @BeforeEach
    void setUp() {
        topic = new ChannelTopic("storage-ws-events");
        publisher = new RedisWsPublisher(redisTemplate, topic);
    }

    @Test
    @Story("Broadcast")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("broadcast: публикует JSON с targetPhone = null")
    void broadcast_publishesJsonWithNullTarget() throws Exception {
        publisher.broadcast("STORAGE_UPDATE", java.util.Map.of("id", 1));

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(redisTemplate).convertAndSend(eq("storage-ws-events"), captor.capture());

        WsMessageDto sent =
                new ObjectMapper().readValue(captor.getValue().toString(), WsMessageDto.class);
        assertThat(sent.type()).isEqualTo("STORAGE_UPDATE");
        assertThat(sent.targetPhone()).isNull();
        assertThat(sent.data()).isNotNull();
    }

    @Test
    @Story("Personal")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("sendToUser: публикует JSON с targetPhone")
    void sendToUser_publishesJsonWithTarget() throws Exception {
        publisher.sendToUser(
                "+79991234567", "REQUEST_STATUS_CHANGED", java.util.Map.of("status", "APPROVED"));

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(redisTemplate).convertAndSend(eq("storage-ws-events"), captor.capture());

        WsMessageDto sent =
                new ObjectMapper().readValue(captor.getValue().toString(), WsMessageDto.class);
        assertThat(sent.targetPhone()).isEqualTo("+79991234567");
        assertThat(sent.type()).isEqualTo("REQUEST_STATUS_CHANGED");
    }

    @Test
    @Story("Ошибки")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("publish: ошибка Redis → проглатывается, не бросает")
    void publish_redisError_doesNotThrow() {
        doThrow(new RuntimeException("redis down"))
                .when(redisTemplate)
                .convertAndSend(anyString(), any());

        // не должно бросить
        publisher.broadcast("TEST", java.util.Map.of());
    }
}
