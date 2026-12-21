package com.storage.rental.config;

import java.nio.charset.StandardCharsets;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import com.storage.rental.service.RedisWsPublisher;
import com.storage.rental.websocket.RedisWebSocketSubscriber;

/**
 * Конфигурация Redis: {@link RedisTemplate}, pub/sub-канал для WebSocket-событий и контейнер
 * слушателей.
 *
 * <p>Ключи и <b>значения</b> сериализуются как строки ({@link StringRedisSerializer}). Это значит,
 * что в Redis можно хранить только {@code String} — любые другие типы (сущности, коллекции, DTO)
 * при записи вызовут {@code ClassCastException} внутри сериализатора.
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>{@link #redisTemplate(RedisConnectionFactory)} — бин {@code RedisTemplate<String, Object>},
 *       который инжектится в сервисы ({@code ClientService}, {@code StorageService}, {@code
 *       RedisSessionService}, {@code RedisWsPublisher}).
 *   <li>{@link #wsTopic()} — бин {@link ChannelTopic} с именем {@value #WS_TOPIC}. Используется и в
 *       {@link RedisWsPublisher} (публикация), и в {@link #redisContainer} (подписка). <b>Один бин
 *       на оба конца</b> — рассогласование имён невозможно.
 *   <li>{@link #messageListener(RedisWebSocketSubscriber)} — адаптер, вызывающий {@code
 *       RedisWebSocketSubscriber.onMessage(String, String)} при получении сообщения из канала.
 * </ul>
 *
 * <p><b>Осторожно (важно):</b>
 *
 * <ul>
 *   <li><b>{@link StringRedisSerializer} ломает кэширование в {@code StorageService}.</b> Сервис
 *       пытается класть в Redis {@code List<StorageUnit>} и {@code List<MyRequestDto>} через {@code
 *       opsForValue().set(...)} — {@code StringRedisSerializer} не умеет сериализовать {@code
 *       List}, бросает исключение. В {@code StorageService} все такие вызовы обёрнуты в {@code
 *       try/catch} — исключение проглатывается, пишется warning в лог, кэш <b>молча не
 *       работает</b>. На чтении ситуация обратная: {@code get(...)} вернёт {@code String} (если там
 *       что-то было), приведение к {@code List<...>} упадёт с {@code ClassCastException}, тоже
 *       проглатывается. Итог: {@code getAvailableUnits} и {@code getMyRequests} <b>каждый раз ходят
 *       в БД</b>, хотя выглядят как кэширующие. <br>
 *       <b>Что делать:</b> либо
 *       <ul>
 *         <li>перевести {@code RedisTemplate} на {@code GenericJackson2JsonRedisSerializer} (тогда
 *             можно хранить объекты), <b>но</b> придётся убрать {@code EAGER}-сериализацию
 *             сущностей и следить за циклами в JSON; или
 *         <li>оставить {@code StringRedisSerializer}, а в сервисах перейти на явную сериализацию
 *             JSON через {@code ObjectMapper} (как уже сделано в {@code ClientService.getById}).
 *       </ul>
 *       Второй вариант безопаснее — меньше сюрпризов от Jackson на сущностях JPA.
 *   <li><b>{@code RedisTemplate<String, Object>} с {@code String}-сериализатором значений —
 *       «типобезопасность обманута».</b> Код выглядит так, будто в Redis можно класть любые {@code
 *       Object}, но фактически только {@code String}. Компилятор не поможет — исключения только в
 *       рантайме. Кандидат на сужение типа до {@code RedisTemplate<String, String>} (если решите
 *       оставить String-сериализатор) — тогда ошибки будут видны при компиляции.
 *   <li><b>{@link MessageListenerAdapter} по умолчанию использует свой сериализатор для
 *       сообщений.</b> Сейчас сообщение публикуется как JSON-строка ({@code RedisWsPublisher}
 *       делает {@code mapper.writeValueAsString} + {@code convertAndSend}). Адаптер по умолчанию
 *       использует {@code JdkSerializationRedisSerializer} для разбора входящих сообщений — это
 *       <b>может привести к {@code SerializationException}</b> при получении строки, которая не
 *       является Java-сериализованным объектом. Проверьте {@code
 *       RedisWebSocketSubscriber.onMessage} — если он принимает {@code String}, адаптеру нужно явно
 *       задать string-сериализатор ({@code adapter.setSerializer(new StringRedisSerializer())}) или
 *       использовать {@code MessageListener}-реализацию с {@code String}-сигнатурой. <br>
 *       Это <b>второй вероятный «тихий» баг</b>: WS-события публикуются, но подписчик может их не
 *       получать.
 *   <li><b>{@code template.afterPropertiesSet()} вручную.</b> В Spring-контексте бин {@code
 *       RedisTemplate} инициализируется автоматически ({@code InitializingBean}). Ручной вызов
 *       безвреден, но избыточен. Оставлен, вероятно, по привычке — не мешает.
 *   <li><b>Нет настройки {@code RedisConnectionFactory}.</b> Конфигурация подключения (хост, порт,
 *       пароль, таймауты) приходит из {@code application.properties} ({@code spring.data.redis.*}).
 *       При старте без Redis приложение упадёт — это fail-fast, что правильно.
 *   <li><b>{@code RedisMessageListenerContainer} — один на приложение.</b> Нормально. При
 *       горизонтальном масштабировании каждый инстанс получит свою копию сообщения — это ок для
 *       pub/sub (все инстансы слушают канал, каждый доставляет своим локальным WS-сессиям).
 * </ul>
 */
@Configuration
public class RedisConfig {

    /** Имя Redis-канала для WebSocket-событий. Используется и publisher'ом, и subscriber'ом. */
    public static final String WS_TOPIC = "storage-ws-events";

    /**
     * Основной {@code RedisTemplate} для приложения.
     *
     * <p><b>Внимание:</b> ключи и значения сериализуются как строки — хранить можно только {@code
     * String}. См. «Осторожно» в Javadoc класса.
     */
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        StringRedisSerializer stringSerializer = new StringRedisSerializer();

        // Используем строковую сериализацию для ключей и значений
        template.setKeySerializer(stringSerializer);
        template.setValueSerializer(stringSerializer);
        template.setHashKeySerializer(stringSerializer);
        template.setHashValueSerializer(stringSerializer);

        template.afterPropertiesSet();
        return template;
    }

    /**
     * Топик Redis-канала для WebSocket-событий. Один бин на оба конца (publisher и subscriber) —
     * рассогласование имени исключено.
     */
    @Bean
    public ChannelTopic wsTopic() {
        return new ChannelTopic(WS_TOPIC);
    }

    @Bean
    public RedisMessageListenerContainer redisContainer(
            RedisConnectionFactory connectionFactory,
            MessageListener messageListener,
            ChannelTopic wsTopic) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(messageListener, wsTopic);
        return container;
    }

    /**
     * Адаптер, маршрутизирующий входящие сообщения из Redis в {@link
     * RedisWebSocketSubscriber#onMessage(String)}.
     *
     * <p>{@link RedisWsPublisher} шлёт plain JSON-строку через {@code
     * RedisTemplate.convertAndSend}, сериализованный {@code StringRedisSerializer}. Здесь читаем
     * тело сообщения как UTF-8 и передаём строку в {@code subscriber.onMessage(String)}.
     *
     * <p><b>Почему не {@code MessageListenerAdapter}:</b> он оборачивает вызов в {@code try/catch
     * (Throwable)} и проглатывает исключения (пишет в лог через {@code handleListenerException}),
     * что делает отладку невозможной и тихо теряет события. Прямая лямбда пробрасывает ошибки — их
     * видно.
     */
    @Bean
    public MessageListener messageListener(RedisWebSocketSubscriber subscriber) {
        return (message, pattern) ->
                subscriber.onMessage(new String(message.getBody(), StandardCharsets.UTF_8));
    }
}
