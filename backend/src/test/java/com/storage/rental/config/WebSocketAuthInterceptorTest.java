package com.storage.rental.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.socket.WebSocketHandler;

import com.storage.rental.service.JwtService;

import io.qameta.allure.*;

@Epic("WebSocket")
@Feature("WebSocketAuthInterceptor")
@ExtendWith(MockitoExtension.class)
class WebSocketAuthInterceptorTest {

    @Mock private JwtService jwtService;
    @Mock private ServerHttpResponse response;
    @Mock private WebSocketHandler handler;

    private WebSocketAuthInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new WebSocketAuthInterceptor(jwtService);
    }

    private ServerHttpRequest requestWithUri(String uri) {
        MockHttpServletRequest servletReq = new MockHttpServletRequest();
        int qIndex = uri.indexOf('?');
        if (qIndex >= 0) {
            servletReq.setRequestURI(uri.substring(0, qIndex));
            servletReq.setQueryString(uri.substring(qIndex + 1));
        } else {
            servletReq.setRequestURI(uri);
        }
        return new ServletServerHttpRequest(servletReq);
    }

    @Test
    @Story("Аутентификация WS")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("нет token → false")
    void beforeHandshake_noToken_returnsFalse() {
        Map<String, Object> attrs = new HashMap<>();
        boolean result =
                interceptor.beforeHandshake(requestWithUri("/ws"), response, handler, attrs);
        assertThat(result).isFalse();
        assertThat(attrs).isEmpty();
    }

    @Test
    @Story("Аутентификация WS")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("пустой token → false")
    void beforeHandshake_blankToken_returnsFalse() {
        Map<String, Object> attrs = new HashMap<>();
        boolean result =
                interceptor.beforeHandshake(requestWithUri("/ws?token="), response, handler, attrs);
        assertThat(result).isFalse();
    }

    @Test
    @Story("Аутентификация WS")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("валидный токен → true, кладёт phone/token в attributes")
    void beforeHandshake_validToken_returnsTrue() {
        when(jwtService.extractPhone("good")).thenReturn("+79991234567");
        when(jwtService.isTokenValid("good")).thenReturn(true);

        Map<String, Object> attrs = new HashMap<>();
        boolean result =
                interceptor.beforeHandshake(
                        requestWithUri("/ws?token=good"), response, handler, attrs);

        assertThat(result).isTrue();
        assertThat(attrs).containsEntry("phone", "+79991234567").containsEntry("token", "good");
    }

    @Test
    @Story("Аутентификация WS")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("невалидный токен → false")
    void beforeHandshake_invalidToken_returnsFalse() {
        when(jwtService.extractPhone("bad")).thenReturn("+79991234567");
        when(jwtService.isTokenValid("bad")).thenReturn(false);

        Map<String, Object> attrs = new HashMap<>();
        boolean result =
                interceptor.beforeHandshake(
                        requestWithUri("/ws?token=bad"), response, handler, attrs);

        assertThat(result).isFalse();
        assertThat(attrs).isEmpty();
    }

    @Test
    @Story("Аутентификация WS")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("исключение при парсинге → false")
    void beforeHandshake_exception_returnsFalse() {
        when(jwtService.extractPhone("broken")).thenThrow(new RuntimeException("jwt error"));

        Map<String, Object> attrs = new HashMap<>();
        boolean result =
                interceptor.beforeHandshake(
                        requestWithUri("/ws?token=broken"), response, handler, attrs);

        assertThat(result).isFalse();
    }

    @Test
    @Story("afterHandshake")
    @DisplayName("afterHandshake: no-op")
    void afterHandshake_doesNothing() {
        interceptor.afterHandshake(requestWithUri("/ws"), response, handler, null);
        // no exception
    }
}
