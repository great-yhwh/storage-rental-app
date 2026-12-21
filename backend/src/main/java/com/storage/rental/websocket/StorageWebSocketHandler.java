package com.storage.rental.websocket;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storage.rental.service.RedisSessionService;

/**
 * WebSocket-обработчик: хранит активные сессии в памяти, регистрирует/удаляет их в Redis,
 * доставляет сообщения (broadcast и персональные).
 *
 * <p>Работает в паре с {@link RedisWebSocketSubscriber}: сообщения из Redis-канала приходят в
 * {@link #sendBroadcast} / {@link #sendToUser}, а этот класс раздаёт их локальным
 * WebSocket-сессиям.
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>Клиент подключается к {@code /ws?token=<JWT>} — Spring вызывает {@link
 *       #afterConnectionEstablished(WebSocketSession)}. Телефон берётся из {@code
 *       session.getAttributes().get("phone")} (положил {@code WebSocketAuthInterceptor}).
 *   <li>Сессия сохраняется в {@code sessions} (мапа {@code phone → WebSocketSession}) и в Redis
 *       ({@code RedisSessionService.registerSession}).
 *   <li>При отключении — {@link #afterConnectionClosed}: удаление из мапы и из Redis.
 *   <li>Доставка — через {@link #sendBroadcast} / {@link #sendToUser}. Вызывать <b>не из
 *       контроллеров напрямую</b>, а через {@code RedisWsPublisher} (который публикует в
 *       Redis-канал, а этот класс получает через {@code RedisWebSocketSubscriber}). Так работает
 *       горизонтальное масштабирование.
 * </ul>
 *
 * <p><b>Осторожно (важно):</b>
 *
 * <ul>
 *   <li><b>Одна сессия на телефон.</b> {@code sessions.put(phone, session)} <b>перезаписывает</b>
 *       предыдущую сессию того же пользователя. Если клиент открывает две вкладки/два устройства —
 *       вторая «затирает» первую. Сообщения уйдут только на последнюю сессию. Для мобильного
 *       приложения (одно устройство) — ок; для мультисессии — нужна мапа {@code phone →
 *       Set<WebSocketSession>}.
 *   <li><b>Сессия в памяти только этого инстанса.</b> При горизонтальном масштабировании (несколько
 *       инстансов) клиент на инстансе A получит broadcast, если сообщение пришло в Redis-канал
 *       <b>каждого</b> инстанса (это так — каждый инстанс подписан). Но персональное сообщение
 *       {@code sendToUser(phone, ...)} уйдёт только если {@code phone} в мапе <b>этого</b>
 *       инстанса. То есть если клиент подключён к инстансу A, а {@code sendToUser} вызван на
 *       инстансе B — сообщение <b>не дойдёт</b>: инстанс B не знает о сессии на A. <br>
 *       <b>Что делать:</b> либо
 *       <ul>
 *         <li>всегда публиковать через {@code RedisWsPublisher.sendToUser} (Redis разошлёт всем
 *             инстансам, и нужный доставит), <b>— сейчас так и есть</b>, если {@code sendToUser}
 *             вызывается только из {@code RedisWebSocketSubscriber};
 *         <li>но если где-то в коде есть прямой вызов {@code webSocketHandler.sendToUser(phone,
 *             ...)} на конкретном инстансе — он сработает только для локальных сессий. Проверьте,
 *             что прямых вызовов нет.
 *       </ul>
 *   <li><b>Нет очистки «зависших» сессий.</b> Если {@code afterConnectionClosed} не вызвался
 *       (например, процесс убит) — запись в мапе останется до перезапуска приложения. В Redis — до
 *       истечения TTL 24 часа. Для корректного закрытия стоит полагаться на контейнер (Spring
 *       вызывает {@code afterConnectionClosed} при штатном завершении).
 *   <li><b>Нет {@code @PreDestroy} для закрытия всех сессий.</b> При штатном завершении приложения
 *       Spring сам закроет сессии (WebSocket-контейнер), но явная очистка мапы + снятие с Redis —
 *       полезно. Сейчас — не делается.
 *   <li><b>Свой {@code ObjectMapper}.</b> {@code private final ObjectMapper mapper = new
 *       ObjectMapper();} — отдельный маппер, <b>не</b> Spring-конфигурированный. Те же проблемы,
 *       что в {@code RedisWsPublisher} / {@code RedisWebSocketSubscriber}: при появлении {@code
 *       LocalDateTime} в {@code data} сериализация упадёт. Инжектить бин {@code ObjectMapper}.
 *   <li><b>{@link #sendBroadcast} и {@link #sendToUser} — публичные, без {@code @Async}.</b>
 *       Вызываются из {@code RedisWebSocketSubscriber.onMessage} (поток Redis-слушателя) синхронно.
 *       Если отправка на медленную сессию «зависнет» — заблокирует поток слушателя и задержит
 *       доставку остальным. Для небольшого числа клиентов — ок; при нагрузке стоит подумать об
 *       асинхронной доставке (executor).
 *   <li><b>{@link #afterConnectionEstablished} шлёт {@code CONNECTED}</b> напрямую в сессию (не
 *       через Redis). Это <b>хорошо</b>: приветствие не зависит от Redis Pub/Sub (который,
 *       возможно, не работает — см. «Осторожно» в {@code RedisConfig}).
 *   <li><b>{@code sendBroadcast}: {@code Map.of("type", type, "data", data)}.</b> Для
 *       broadcast-сообщений поле {@code targetPhone} не включается — это соответствует {@code
 *       WsMessageDto} с {@code targetPhone = null}. Клиент видит только {@code type} и {@code
 *       data}. Ок.
 *   <li><b>Нет {@code @Transactional} и работы с БД.</b> Класс чисто транспортный — ок.
 *   <li><b>Логирование:</b> INFO при подключении/отключении, WARN при ошибке отправки. Токен не
 *       логируется — хорошо. Телефон логируется — это PII; для прода стоит либо не логировать, либо
 *       маскировать.
 * </ul>
 */
@Component
public class StorageWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(StorageWebSocketHandler.class);
    private final ObjectMapper mapper = new ObjectMapper();
    private final RedisSessionService redisSessionService;

    // телефон -> локальный сокет
    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();

    public StorageWebSocketHandler(RedisSessionService redisSessionService) {
        this.redisSessionService = redisSessionService;
    }

    /**
     * Вызывается при успешном подключении. Сохраняет сессию в локальной мапе и регистрирует её в
     * Redis, шлёт приветственное {@code CONNECTED}.
     *
     * <p><b>Осторожно:</b> {@code sessions.put(phone, session)} перезаписывает предыдущую сессию
     * того же телефона — мультисессия не поддерживается. См. Javadoc класса.
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String phone = (String) session.getAttributes().get("phone");
        if (phone != null) {
            sessions.put(phone, session);
            // Записываем сессию в Redis
            redisSessionService.registerSession(phone, session.getId());
            log.info("[WS] connected & stored in Redis: {}", phone);
        }

        send(
                session,
                Map.of(
                        "type", "CONNECTED",
                        "message", "Добро пожаловать!"));
    }

    /** Вызывается при закрытии соединения. Удаляет сессию из локальной мапы и из Redis. */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String phone = (String) session.getAttributes().get("phone");
        if (phone != null) {
            sessions.remove(phone);
            // Удаляем сессию из Redis
            redisSessionService.removeSession(phone);
            log.info("[WS] disconnected & removed from Redis: {} ({})", phone, status);
        }
    }

    /**
     * Широковещательная отправка всем локальным сессиям. Вызывается из {@code
     * RedisWebSocketSubscriber} при получении broadcast-сообщения из Redis.
     *
     * <p><b>Осторожно:</b> синхронная рассылка в потоке Redis-слушателя — см. Javadoc класса.
     *
     * @param type тип события
     * @param data полезная нагрузка
     */
    public void sendBroadcast(String type, Object data) {
        String json = serialize(Map.of("type", type, "data", data));
        if (json == null) return;

        sessions.values().forEach(s -> sendRaw(s, json));
    }

    /**
     * Персональная отправка конкретному клиенту по телефону. Вызывается из {@code
     * RedisWebSocketSubscriber} при получении сообщения с {@code targetPhone}.
     *
     * <p><b>Осторожно:</b> доставит только если {@code phone} есть в мапе <b>этого</b> инстанса.
     * При горизонтальном масштабировании — см. Javadoc класса.
     *
     * @param phone телефон клиента-получателя
     * @param type тип события
     * @param data полезная нагрузка
     */
    public void sendToUser(String phone, String type, Object data) {
        WebSocketSession session = sessions.get(phone);
        if (session != null && session.isOpen()) {
            send(session, Map.of("type", type, "data", data));
        }
    }

    /**
     * Сериализует payload и отправляет в сессию. No-op, если сериализация не удалась (ошибка
     * залогирована).
     */
    private void send(WebSocketSession session, Object payload) {
        String json = serialize(payload);
        if (json != null) {
            sendRaw(session, json);
        }
    }

    /**
     * Отправляет готовую JSON-строку в сессию. No-op, если сессия {@code null} или закрыта; ошибка
     * отправки логируется и проглатывается.
     */
    private void sendRaw(WebSocketSession session, String json) {
        if (session != null && session.isOpen()) {
            try {
                session.sendMessage(new TextMessage(json));
            } catch (IOException e) {
                log.warn("[WS] send error to session {}", session.getId(), e);
            }
        }
    }

    /** Сериализует объект в JSON. При ошибке логирует и возвращает {@code null}. */
    private String serialize(Object obj) {
        try {
            return mapper.writeValueAsString(obj);
        } catch (Exception e) {
            log.error("[WS] serialize error", e);
            return null;
        }
    }
}
