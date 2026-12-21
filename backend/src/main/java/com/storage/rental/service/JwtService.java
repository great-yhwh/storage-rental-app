package com.storage.rental.service;

import java.util.Date;
import java.util.Map;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

/**
 * Генерация и проверка JWT-токенов (библиотека JJWT).
 *
 * <p>Токен — единственный «носитель» аутентификации клиента: {@code subject} = телефон клиента,
 * дополнительный claim {@code clientId} = {@code Client.id}. Подписывается HMAC-ключом, полученным
 * из {@code jwt.secret} (Base64).
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>{@link #generateToken(Long, String)} — при успешном входе (см. {@code
 *       ClientService.authenticate} / контроллер входа).
 *   <li>{@link #isTokenValid(String)} — в {@code JwtAuthenticationFilter} перед пропуском запроса в
 *       контроллер.
 *   <li>{@link #extractPhone(String)} / {@link #extractClientId(String)} — для построения {@code
 *       Authentication} и определения текущего клиента в контроллерах/сервисах.
 * </ul>
 *
 * <p><b>Конфигурация</b> ({@code application.properties}):
 *
 * <ul>
 *   <li>{@code jwt.secret} — Base64-строка. После декодирования должна быть <b>не короче 32
 *       байт</b> (256 бит) для HS256/HS384/HS512. Меньший ключ приведёт к {@code WeakKeyException}
 *       при первом же вызове {@link #generateToken}.
 *   <li>{@code jwt.expiration} — время жизни токена в <b>миллисекундах</b>.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>{@link #extractClientId} может бросать исключение на неожиданном типе claim.</b> JJWT
 *       при парсинге JSON-числа может десериализовать его как {@code Integer}/{@code Double}, а не
 *       {@code Long}, в зависимости от размера. {@code get("clientId", Long.class)} в старых
 *       версиях JJWT падал с {@code RequiredTypeException}. Если это проявится — используйте {@code
 *       ((Number) claims.get("clientId")).longValue()}.
 *   <li><b>{@link #isTokenValid} — «широкая» проверка.</b> Она ловит <b>все</b> исключения и
 *       возвращает {@code false}, включая: истёкший токен, неверная подпись, битый токен,
 *       неподдерживаемый алгоритм. Это удобно для фильтра, но затрудняет диагностику — если нужно
 *       логировать причину, делайте это до вызова или разбирайте исключения отдельно.
 *   <li><b>Нет refresh-токена.</b> Если срок жизни короткий — клиенту придётся логиниться заново.
 *       Если длинный — украденный токен «живёт» долго. Продумайте стратегию (refresh, короткий
 *       access).
 *   <li><b>Нет отзыва токена.</b> После логаута/блокировки клиента выданный токен продолжает
 *       работать до истечения срока. Для «мгновенного» отзыва нужен blacklist/whitelist (например,
 *       в Redis) — сейчас этого нет.
 *   <li><b>Нет {@code issuer}/{@code audience}.</b> Если сервис когда-либо начнёт принимать токены
 *       от другого компонента — добавьте проверку {@code iss}/{@code aud}, иначе можно принять
 *       чужой токен, подписанный тем же ключом.
 *   <li><b>Секрет в {@code application.properties}.</b> Убедитесь, что для прод-окружения секрет
 *       приходит из переменных окружения/секрет-хранилища, а не лежит в репозитории.
 * </ul>
 */
@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private long expiration;

    /**
     * Генерирует JWT для клиента.
     *
     * @param clientId {@code Client.id} — попадёт в claim {@code clientId}
     * @param phone телефон клиента — попадёт в {@code subject}
     * @return подписанный компактный JWT
     */
    public String generateToken(Long clientId, String phone) {
        return Jwts.builder()
                .subject(phone)
                .claims(Map.of("clientId", clientId, "role", "CLIENT"))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * Извлекает роль из claim'ов токена.
     *
     * <p>Для клиентских токенов — {@code "CLIENT"}. В {@link
     * com.storage.rental.config.JwtAuthenticationFilter} роль превращается в {@code
     * SimpleGrantedAuthority("ROLE_" + role)} — чтобы работали {@code hasRole("CLIENT")} и
     * подобные.
     *
     * <p><b>Осторожно:</b> старые токены (выданные до этого изменения) claim'а {@code role} не
     * содержат — метод вернёт {@code null}. {@code JwtAuthenticationFilter} в этом случае не
     * добавляет authority — такой токен всё равно аутентифицирует, но без роли. После истечения
     * срока старых токенов (см. {@code jwt.expiration}) проблема уходит сама.
     *
     * @param token JWT
     * @return роль (обычно {@code "CLIENT"}) или {@code null}, если claim отсутствует
     * @throws io.jsonwebtoken.JwtException если токен невалиден/истёк
     */
    public String extractRole(String token) {
        return extractAllClaims(token).get("role", String.class);
    }

    /**
     * Извлекает телефон ({@code subject}) из токена.
     *
     * @param token JWT
     * @return телефон клиента
     * @throws io.jsonwebtoken.JwtException если токен невалиден/истёк
     */
    public String extractPhone(String token) {
        return extractAllClaims(token).getSubject();
    }

    /**
     * Извлекает {@code clientId} из claim'ов токена.
     *
     * @param token JWT
     * @return идентификатор клиента
     * @throws io.jsonwebtoken.JwtException если токен невалиден/истёк
     */
    public Long extractClientId(String token) {
        return extractAllClaims(token).get("clientId", Long.class);
    }

    /**
     * Проверяет валидность токена: подпись, срок действия, структура. Любая ошибка (включая
     * истечение срока) → {@code false}.
     *
     * <p>Побочный эффект: метод «проглатывает» все исключения. Если нужна причина отказа —
     * разбирайте токен через {@link #extractPhone(String)} в {@code try/catch}.
     *
     * @param token JWT
     * @return {@code true}, если токен валиден и не истёк
     */
    public boolean isTokenValid(String token) {
        try {
            Claims claims = extractAllClaims(token);
            return !claims.getExpiration().before(new Date());
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Парсит и проверяет подпись/срок токена.
     *
     * @throws io.jsonwebtoken.JwtException если токен невалиден
     */
    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /** Строит HMAC-ключ из Base64-строки {@link #secret}. */
    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secret);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
