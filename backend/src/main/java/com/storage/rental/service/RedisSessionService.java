package com.storage.rental.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

/**
 * Хранилище WebSocket-сессий в Redis.
 *
 * <p>Обеспечивает «онлайн-статус» клиентов: при подключении WebSocket (см. {@code
 * StorageWebSocketHandler}) сессия регистрируется в Redis под ключом {@code ws:session:<phone>};
 * при дисконнекте — удаляется. Используется для проверки «онлайн ли пользователь» и для рассылки
 * персональных сообщений.
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>{@link #registerSession(String, String)} — при {@code afterConnectionEstablished} в
 *       WebSocket-обработчике.
 *   <li>{@link #removeSession(String)} — при {@code afterConnectionClosed} / ошибке.
 *   <li>{@link #isUserOnline(String)} — проверить статус перед отправкой push/персонального
 *       WS-сообщения.
 *   <li>{@link #getOnlineUsers()} — для админ-дашборда/метрик.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>{@link #getOnlineUsers()} использует {@code KEYS}.</b> Команда {@code KEYS ws:session:*}
 *       — <b>O(N) по всей БД Redis</b> и блокирует Redis на время выполнения. На проде с большим
 *       количеством ключей это неприемлемо. Замените на {@code SCAN} ({@code
 *       RedisTemplate.scan(...)} или {@code opsForValue()...}). Для маленькой инсталляции —
 *       терпимо.
 *   <li><b>Одна сессия на телефон.</b> Ключ — {@code ws:session:<phone>}, поэтому второе
 *       подключение того же пользователя <b>перезапишет</b> данные первой сессии. Реальная
 *       мультисессия (несколько вкладок/ устройств) не поддерживается. Если нужно — ключ должен
 *       включать {@code sessionId}.
 *   <li><b>TTL 24 часа не продлевается.</b> Если WebSocket живёт дольше 24 часов, ключ истечёт, и
 *       {@code isUserOnline} начнёт возвращать {@code false}, хотя соединение ещё активно. Нужно
 *       либо продлевать TTL при активности (heartbeat), либо пересматривать срок.
 *   <li><b>Нет обработки «зависших» сессий.</b> Если процесс упал без {@code removeSession}, ключ
 *       провисит до истечения TTL — пользователь будет «онлайн» 24 часа после падения. Для
 *       критичных сценариев — используйте heartbeat с коротким TTL.
 *   <li><b>{@code RedisTemplate<String, Object>}.</b> В хэш пишутся {@code String}-значения, но
 *       сериализатор значения должен корректно их обрабатывать (см. {@code RedisConfig}). Если
 *       настроен JDK-сериализатор — ключи/значения будут «бинарными» в Redis, что затрудняет
 *       отладку через {@code redis-cli}. Обычно для таких сервисов настраивают JSON-сериализатор.
 *   <li><b>Телефон в открытом виде как ключ.</b> PII в Redis. Для продакшена — приемлемо, если
 *       Redis защищён и не логируется; иначе — рассмотрите хеширование/токенизацию.
 * </ul>
 */
@Service
public class RedisSessionService {

    /** Префикс ключей сессий в Redis. */
    private static final String KEY_PREFIX = "ws:session:";

    private final RedisTemplate<String, Object> redisTemplate;

    public RedisSessionService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * Регистрирует WebSocket-сессию в Redis с TTL 24 часа. Второе подключение того же {@code phone}
     * перезапишет первую сессию.
     *
     * @param phone телефон клиента (используется как ключ)
     * @param sessionId идентификатор WebSocket-сессии (см. {@code WebSocketSession.getId()})
     */
    public void registerSession(String phone, String sessionId) {
        String key = KEY_PREFIX + phone;
        Map<String, Object> sessionData =
                Map.of(
                        "sessionId",
                        sessionId,
                        "phone",
                        phone,
                        "connectedAt",
                        LocalDateTime.now().toString(),
                        "status",
                        "ONLINE");
        // Храним данные сессии (TTL 24 часа)
        redisTemplate.opsForHash().putAll(key, sessionData);
        redisTemplate.expire(key, Duration.ofHours(24));
    }

    /**
     * Удаляет сессию из Redis при дисконнекте. No-op, если ключа нет.
     *
     * @param phone телефон клиента
     */
    public void removeSession(String phone) {
        redisTemplate.delete(KEY_PREFIX + phone);
    }

    /**
     * Проверяет, есть ли активная сессия пользователя.
     *
     * @param phone телефон клиента
     * @return {@code true}, если ключ сессии существует в Redis
     */
    public boolean isUserOnline(String phone) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(KEY_PREFIX + phone));
    }

    /**
     * Возвращает телефоны всех пользователей с активной сессией.
     *
     * <p><b>Осторожно:</b> использует {@code KEYS} — блокирует Redis, см. Javadoc класса.
     *
     * @return множество телефонов; пустое, если онлайн-сессий нет
     */
    public Set<String> getOnlineUsers() {
        Set<String> keys = redisTemplate.keys(KEY_PREFIX + "*");
        if (keys == null) return Set.of();
        return keys.stream()
                .map(k -> k.replace(KEY_PREFIX, ""))
                .collect(java.util.stream.Collectors.toSet());
    }
}
