package com.storage.rental.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.security.crypto.password.PasswordEncoder;

import io.qameta.allure.*;
import io.swagger.v3.oas.models.OpenAPI;

/** Тесты конфигурационных бинов: создание и базовая конфигурация. */
@Epic("Config")
class ConfigBeansTest {

    @Test
    @Story("PasswordConfig")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("passwordEncoder: BCrypt-энкодер работает")
    void passwordEncoderBean() {
        PasswordEncoder encoder = new PasswordConfig().passwordEncoder();
        String hash = encoder.encode("secret");
        assertThat(encoder.matches("secret", hash)).isTrue();
        assertThat(encoder.matches("wrong", hash)).isFalse();
    }

    @Test
    @Story("OpenApiConfig")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("customOpenAPI: метаданные заданы")
    void openApiBean() {
        OpenAPI api = new OpenApiConfig().customOpenAPI();
        assertThat(api.getInfo().getTitle()).isNotBlank();
        assertThat(api.getInfo().getVersion()).isNotBlank();
        assertThat(api.getInfo().getDescription()).isNotBlank();
    }

    @Test
    @Story("SecurityConfig")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("jwtAuthenticationFilterRegistration: отключён (setEnabled(false))")
    void jwtAuthenticationFilterRegistration_disabled() {
        JwtAuthenticationFilter filter =
                new JwtAuthenticationFilter(mock(com.storage.rental.service.JwtService.class));
        SecurityConfig config =
                new SecurityConfig(
                        filter,
                        mock(com.storage.rental.service.AdminUserDetailsService.class),
                        new PasswordConfig().passwordEncoder());

        FilterRegistrationBean<JwtAuthenticationFilter> registration =
                config.jwtAuthenticationFilterRegistration(filter);

        assertThat(registration.isEnabled()).isFalse();
        assertThat(registration.getFilter()).isSameAs(filter);
    }
}
