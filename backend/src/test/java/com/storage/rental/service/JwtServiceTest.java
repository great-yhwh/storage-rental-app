package com.storage.rental.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.Base64;
import java.util.Date;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.qameta.allure.*;

@Epic("Security")
@Feature("JWT")
class JwtServiceTest {

    /**
     * Base64-строка от 32 байт (256 бит) — валидный ключ для HS256. Фиксированный — чтобы тесты
     * были детерминированными.
     */
    private static final String SECRET_BASE64 =
            Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());

    private static final long EXPIRATION_MS = 3_600_000L; // 1 час

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secret", SECRET_BASE64);
        ReflectionTestUtils.setField(jwtService, "expiration", EXPIRATION_MS);
    }

    @Test
    @Story("Генерация токена")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("generateToken: создаёт токен с phone в subject и clientId в claim")
    void generateToken_containsPhoneAndClientId() {
        // Act
        String token = jwtService.generateToken(42L, "+79991234567");

        // Assert
        assertThat(token).isNotBlank();
        assertThat(jwtService.extractPhone(token)).isEqualTo("+79991234567");
        assertThat(jwtService.extractClientId(token)).isEqualTo(42L);
    }

    @Test
    @Story("Генерация токена")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("extractRole: возвращает 'CLIENT'")
    void extractRole_returnsClient() {
        String token = jwtService.generateToken(42L, "+79991234567");
        assertThat(jwtService.extractRole(token)).isEqualTo("CLIENT");
    }

    @Test
    @Story("Валидация токена")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("isTokenValid: валидный токен → true")
    void isTokenValid_validToken_returnsTrue() {
        String token = jwtService.generateToken(1L, "+79991234567");
        assertThat(jwtService.isTokenValid(token)).isTrue();
    }

    @Test
    @Story("Валидация токена")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("isTokenValid: истёкший токен → false")
    void isTokenValid_expiredToken_returnsFalse() {
        // Отрицательный expiration → токен создаётся уже истёкшим
        ReflectionTestUtils.setField(jwtService, "expiration", -1000L);
        String expiredToken = jwtService.generateToken(1L, "+79991234567");

        assertThat(jwtService.isTokenValid(expiredToken)).isFalse();
    }

    @Test
    @Story("Валидация токена")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("isTokenValid: токен с чужой подписью → false")
    void isTokenValid_differentSignature_returnsFalse() {
        // Токен, подписанный другим ключом
        byte[] wrongKey = new byte[32];
        Arrays.fill(wrongKey, (byte) 0xAA);
        SecretKey wrongSigningKey = Keys.hmacShaKeyFor(wrongKey);

        String forged =
                Jwts.builder()
                        .subject("+79991234567")
                        .claim("clientId", 1L)
                        .issuedAt(new Date())
                        .expiration(new Date(System.currentTimeMillis() + EXPIRATION_MS))
                        .signWith(wrongSigningKey)
                        .compact();

        assertThat(jwtService.isTokenValid(forged)).isFalse();
    }

    @Test
    @Story("Валидация токена")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("isTokenValid: некорректная строка → false")
    void isTokenValid_malformedToken_returnsFalse() {
        assertThat(jwtService.isTokenValid("not.a.valid.token")).isFalse();
        assertThat(jwtService.isTokenValid("")).isFalse();
        assertThat(jwtService.isTokenValid("   ")).isFalse();
    }
}
