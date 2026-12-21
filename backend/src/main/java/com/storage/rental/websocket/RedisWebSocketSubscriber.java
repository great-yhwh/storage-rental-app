package com.storage.rental.websocket;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storage.rental.dto.WsMessageDto;

/**
 * Подписчик Redis-канала WebSocket-событий.
 *
 * <p>Вызывается {@code MessageListenerAdapter} (см. {@code RedisConfig.messageListener}) при
 * получении сообщения из канала {@code storage-ws-events}. Десериализует JSON в {@link
 * WsMessageDto} и маршрутизирует:
 *
 * <ul>
 *   <li>{@code targetPhone != null} → {@link StorageWebSocketHandler#sendToUser} — персональное
 *       сообщение;
 *   <li>{@code targetPhone == null} → {@link StorageWebSocketHandler#sendBroadcast} — всем
 *       локальным сессиям.
 * </ul>
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>Регистрируется как бин и передаётся в {@code MessageListenerAdapter} в {@code RedisConfig}.
 *   <li>Вручную из кода <b>не вызывать</b> — это точка входа для Redis-сообщений.
 * </ul>
 *
 * <p><b>Осторожно (важно):</b>
 *
 * <ul>
 *   <li><b>Метод {@code onMessage(String)} — сигнатура важна.</b> {@code MessageListenerAdapter}
 *       вызывает метод по имени ({@code "onMessage"}). Принимаемый тип — {@code String}. <b>Но</b>
 *       адаптер по умолчанию использует {@code JdkSerializationRedisSerializer} для разбора байтов
 *       сообщения — а publisher шлёт JSON-строку ({@code RedisWsPublisher} делает {@code
 *       mapper.writeValueAsString} + {@code convertAndSend}, и {@code RedisTemplate} сериализует её
 *       как строку через {@code StringRedisSerializer}). JDK-десериализация на plain JSON упадёт с
 *       {@code SerializationException} <b>до</b> вызова {@code onMessage}. В итоге: <b>WS-события
 *       через Redis не доставляются</b>. Исключение логируется Spring'ом, но не доходит до этого
 *       {@code onMessage}. <br>
 *       <b>Что делать:</b> в {@code RedisConfig} задать адаптеру string-сериализатор: {@code
 *       adapter.setSerializer(new StringRedisSerializer());} либо заменить {@code
 *       MessageListenerAdapter} на реализацию {@code MessageListener} с явным {@code new
 *       String(message.getBody(), UTF_8)}.
 *   <li><b>Свой {@code ObjectMapper}.</b> {@code private final ObjectMapper mapper = new
 *       ObjectMapper();} — отдельный маппер, <b>не</b> Spring-конфигурированный. При появлении
 *       {@code LocalDateTime} в {@code data} десериализация упадёт. Инжектить бин {@code
 *       ObjectMapper}.
 *   <li><b>{@code WsMessageDto.data} — {@code Object}.</b> При десериализации Jackson превратит
 *       {@code data} в {@code LinkedHashMap} (для объектов) или {@code ArrayList} (для массивов), а
 *       не в исходный тип. {@code StorageWebSocketHandler} потом сериализует это обратно в JSON —
 *       работает, но <b>типы теряются</b> (например, {@code LocalDateTime} в {@code data} станет
 *       строкой). Для текущих {@code Map<String, Object>} — ок.
 *   <li><b>{@code onMessage} ловит все исключения и логирует сообщение целиком.</b> В логе окажется
 *       тело сообщения, включая {@code targetPhone} (PII) и {@code data}. Для прода стоит либо не
 *       логировать тело, либо маскировать.
 *   <li><b>Нет проверки, что {@code message} — валидный JSON ожидаемой структуры.</b> Если в канал
 *       попадёт «мусор» (например, от другого приложения), {@code readValue} упадёт — ошибка
 *       залогируется. Ок.
 *   <li><b>Нет обработки неизвестных {@code type}.</b> {@code type} передаётся в {@code
 *       StorageWebSocketHandler} как есть — клиент сам решает, что делать. Если понадобится
 *       серверная валидация типов — добавляйте whitelist/switch.
 *   <li><b>Порядок доставки не гарантирован.</b> Redis Pub/Sub не гарантирует порядок между разными
 *       подписчиками (но внутри одного канала порядок сохраняется). Для WS-событий обычно ок.
 *   <li><b>Нет подтверждения доставки.</b> Pub/Sub — «fire and forget»: если инстанс не был
 *       подписан в момент публикации (упал/перезапускается), сообщение потеряно. Для критичных
 *       уведомлений — нужна персистентная очередь (Redis Streams, Kafka).
 * </ul>
 */
@Component
public class RedisWebSocketSubscriber {

    private static final Logger log = LoggerFactory.getLogger(RedisWebSocketSubscriber.class);
    private final StorageWebSocketHandler webSocketHandler;
    private final ObjectMapper mapper = new ObjectMapper();

    public RedisWebSocketSubscriber(StorageWebSocketHandler webSocketHandler) {
        this.webSocketHandler = webSocketHandler;
    }

    /**
     * Точка входа для сообщений из Redis-канала. Десериализует JSON в {@link WsMessageDto} и
     * маршрутизирует в {@link StorageWebSocketHandler}.
     *
     * <p><b>Осторожно:</b> из-за несовпадения сериализаторов (адаптер в {@code RedisConfig}
     * использует JDK, а publisher шлёт JSON-строку) этот метод, вероятно, <b>не вызывается</b> —
     * см. «Осторожно» в Javadoc класса.
     *
     * @param message JSON-строка сообщения из Redis
     */
    public void onMessage(String message) {
        try {
            WsMessageDto wsMessage = mapper.readValue(message, WsMessageDto.class);

            if (wsMessage.targetPhone() != null) {
                // Персональное сообщение конкретному клиенту
                webSocketHandler.sendToUser(
                        wsMessage.targetPhone(), wsMessage.type(), wsMessage.data());
            } else {
                // Широковещательное сообщение всем
                webSocketHandler.sendBroadcast(wsMessage.type(), wsMessage.data());
            }
        } catch (Exception e) {
            log.error("[Redis WS] Ошибка десериализации сообщения: {}", message, e);
        }
    }
}
