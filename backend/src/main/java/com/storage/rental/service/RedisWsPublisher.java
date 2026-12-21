package com.storage.rental.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storage.rental.dto.WsMessageDto;

/**
 * Публикация WebSocket-событий через Redis Pub/Sub.
 *
 * <p>Сервер не хранит WebSocket-сессии в памяти — вместо этого сообщения публикуются в Redis-канал
 * ({@link ChannelTopic}), а {@code RedisWebSocketSubscriber} на каждом инстансе приложения читает
 * канал и доставляет сообщения локальным сессиям ({@code StorageWebSocketHandler}). Это позволяет
 * горизонтально масштабировать приложение: клиент на инстансе A получит сообщение, опубликованное
 * инстансом B.
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>{@link #broadcast(String, Object)} — событие всем подключённым клиентам ({@code targetPhone
 *       == null}).
 *   <li>{@link #sendToUser(String, String, Object)} — персональное событие конкретному клиенту по
 *       телефону.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>Ошибки публикации проглатываются.</b> {@code publish} ловит все исключения и пишет в
 *       лог; вызывающий код не узнает, что событие не ушло. Для критичных уведомлений (например,
 *       смена статуса заявки) это может привести к «молчаливой» потере. Если надёжность важна —
 *       возвращайте {@code boolean} или бросайте исключение, а вызывающий пусть решает.
 *   <li><b>Свой {@code ObjectMapper}.</b> Поле {@code private final ObjectMapper mapper = new
 *       ObjectMapper();} создаёт отдельный маппер, <b>не</b> Spring-конфигурированный. Если в
 *       приложении настроен {@code ObjectMapper} с {@code JavaTimeModule} / {@code NON_NULL} /
 *       кастомными сериализаторами — здесь они не применятся. Для текущих {@code Map<String,
 *       Object>} с простыми значениями это работает, но при появлении {@code LocalDateTime} в
 *       {@code data} сериализация упадёт. <b>Рекомендация:</b> инжектить {@code ObjectMapper} из
 *       Spring.
 *   <li><b>Нет подтверждения доставки.</b> Redis Pub/Sub — «fire and forget»: если в момент
 *       публикации не было подписчиков (например, все инстансы лежали), сообщение потеряно
 *       навсегда. Для событий, которые должны пережить простой, нужна персистентная очередь (Redis
 *       Streams, Kafka) — Pub/Sub для этого не подходит.
 *   <li><b>Публикация внутри транзакции.</b> {@code StorageService} вызывает {@code broadcast} до
 *       коммита транзакции — см. «Осторожно» в Javadoc {@code StorageService}. Это проблема не
 *       этого класса, а вызывающего кода, но стоит помнить: {@code broadcast} не знает о
 *       транзакциях.
 *   <li><b>{@code data} — {@code Object}.</b> Сериализуется в JSON через {@code ObjectMapper}.
 *       Договорённость «тип события → структура data» не зафиксирована (см. Javadoc {@code
 *       WsMessageDto}). При изменении формата старые подписчики могут сломаться.
 *   <li><b>Телефон в открытом виде.</b> {@link #sendToUser} кладёт {@code targetPhone} в сообщение
 *       — PII в Redis-канале. Убедитесь, что Redis защищён (пароль/TLS/сеть) и что сообщения не
 *       логируются целиком в продакшене.
 *   <li><b>Имя топика — из бина {@link ChannelTopic}.</b> Проверьте {@code WebSocketConfig}/{@code
 *       RedisConfig}: там должен быть определён бин {@code ChannelTopic} с тем же именем, что
 *       слушает {@code RedisWebSocketSubscriber}. Рассогласование имён → сообщения «уходят в
 *       пустоту».
 * </ul>
 */
@Service
public class RedisWsPublisher {

    private static final Logger log = LoggerFactory.getLogger(RedisWsPublisher.class);
    private final RedisTemplate<String, Object> redisTemplate;
    private final ChannelTopic topic;
    private final ObjectMapper mapper = new ObjectMapper();

    public RedisWsPublisher(RedisTemplate<String, Object> redisTemplate, ChannelTopic wsTopic) {
        this.redisTemplate = redisTemplate;
        this.topic = wsTopic;
    }

    /**
     * Публикует событие всем подключённым клиентам ({@code targetPhone == null}).
     *
     * @param type тип события (см. {@code WsMessageDto.type})
     * @param data полезная нагрузка; сериализуется в JSON
     */
    public void broadcast(String type, Object data) {
        publish(new WsMessageDto(type, null, data));
    }

    /**
     * Публикует персональное событие конкретному клиенту.
     *
     * @param phone телефон клиента-получателя
     * @param type тип события
     * @param data полезная нагрузка
     */
    public void sendToUser(String phone, String type, Object data) {
        publish(new WsMessageDto(type, phone, data));
    }

    /**
     * Сериализует сообщение в JSON и публикует в Redis-канал. Все исключения логируются и не
     * пробрасываются — см. «Осторожно» в Javadoc класса.
     */
    private void publish(WsMessageDto message) {
        try {
            String json = mapper.writeValueAsString(message);
            redisTemplate.convertAndSend(topic.getTopic(), json);
        } catch (Exception e) {
            log.error("[Redis Publish] Ошибка отправки события в Redis", e);
        }
    }
}
