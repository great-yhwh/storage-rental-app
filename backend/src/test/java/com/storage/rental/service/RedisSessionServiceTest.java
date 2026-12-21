package com.storage.rental.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;

import io.qameta.allure.*;

@Epic("Sessions")
@Feature("RedisSessionService")
@ExtendWith(MockitoExtension.class)
class RedisSessionServiceTest {

    @Mock private RedisTemplate<String, Object> redisTemplate;
    @Mock private HashOperations<String, Object, Object> hashOps;

    @InjectMocks private RedisSessionService service;

    @BeforeEach
    void setUp() {
        lenient().when(redisTemplate.opsForHash()).thenReturn(hashOps);
    }

    @Test
    @Story("Регистрация сессии")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("registerSession: кладёт в hash и выставляет TTL 24ч")
    void registerSession_storesDataAndSetsTtl() {
        service.registerSession("+79991234567", "session-1");

        ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
        verify(hashOps).putAll(eq("ws:session:+79991234567"), captor.capture());
        verify(redisTemplate).expire(eq("ws:session:+79991234567"), any());
        Map<String, Object> data = captor.getValue();
        assertThat(data)
                .containsEntry("sessionId", "session-1")
                .containsEntry("phone", "+79991234567")
                .containsEntry("status", "ONLINE")
                .containsKey("connectedAt");
    }

    @Test
    @Story("Удаление сессии")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("removeSession: удаляет ключ")
    void removeSession_deletesKey() {
        service.removeSession("+79991234567");
        verify(redisTemplate).delete("ws:session:+79991234567");
    }

    @Test
    @Story("Проверка онлайна")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("isUserOnline: ключ есть → true")
    void isUserOnline_present_returnsTrue() {
        when(redisTemplate.hasKey("ws:session:+79991234567")).thenReturn(true);
        assertThat(service.isUserOnline("+79991234567")).isTrue();
    }

    @Test
    @Story("Проверка онлайна")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("isUserOnline: ключа нет → false")
    void isUserOnline_absent_returnsFalse() {
        when(redisTemplate.hasKey("ws:session:+79991234567")).thenReturn(false);
        assertThat(service.isUserOnline("+79991234567")).isFalse();
    }

    @Test
    @Story("Проверка онлайна")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("isUserOnline: null от hasKey → false")
    void isUserOnline_null_returnsFalse() {
        when(redisTemplate.hasKey(anyString())).thenReturn(null);
        assertThat(service.isUserOnline("+79991234567")).isFalse();
    }

    @Test
    @Story("Список онлайн")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("getOnlineUsers: возвращает телефоны без префикса")
    void getOnlineUsers_stripsPrefix() {
        when(redisTemplate.keys("ws:session:*"))
                .thenReturn(Set.of("ws:session:+79991234567", "ws:session:+79997654321"));

        Set<String> result = service.getOnlineUsers();

        assertThat(result).containsExactlyInAnyOrder("+79991234567", "+79997654321");
    }

    @Test
    @Story("Список онлайн")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("getOnlineUsers: keys вернул null → пустое множество")
    void getOnlineUsers_null_returnsEmpty() {
        when(redisTemplate.keys("ws:session:*")).thenReturn(null);
        assertThat(service.getOnlineUsers()).isEmpty();
    }
}
