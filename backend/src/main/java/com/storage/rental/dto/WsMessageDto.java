package com.storage.rental.dto;

import java.io.Serializable;

/**
 * Конверт WebSocket-сообщения (и Redis pub/sub).
 *
 * <p>Единый формат сообщений, которыми обмениваются сервер и клиенты через WebSocket (см. {@code
 * StorageWebSocketHandler}), а также внутренний формат для Redis-канала (см. {@code
 * RedisWsPublisher} / {@code RedisWebSocketSubscriber}). {@code Serializable} нужен для
 * сериализации в Redis (если используется Java-сериализация) или для единообразия транспорта.
 *
 * <p><b>Поля:</b>
 *
 * <ul>
 *   <li>{@code type} — тип сообщения (например, {@code "REQUEST_STATUS_CHANGED"}, {@code "PING"}).
 *       По нему клиент/сервер маршрутизирует обработку. Свободная строка — набор значений
 *       определяется кодом.
 *   <li>{@code targetPhone} — телефон клиента-получателя. По нему сообщение адресуется конкретной
 *       сессии (см. {@code StorageWebSocketHandler}, где хранится мапа «телефон → сессия»). Для
 *       broadcast-сообщений может быть {@code null} — уточняйте в обработчике.
 *   <li>{@code data} — полезная нагрузка. Тип {@code Object} — <b>не типизировано</b>: конкретный
 *       класс зависит от {@code type}. См. «Осторожно».
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>{@code data} — {@code Object}.</b> Это значит, что компилятор не проверяет соответствие
 *       {@code type} и структуры {@code data}. Договорённость «какой {@code type} → какой формат
 *       {@code data}» существует только в коде и документации (которой пока нет). Настоятельно
 *       рекомендую:
 *       <ul>
 *         <li>зафиксировать таблицу «{@code type} → формат {@code data}» в этом Javadoc или в
 *             отдельном документе;
 *         <li>рассмотреть типизированные подклассы/обёртки (sealed-иерархия, {@code data} как
 *             конкретный тип) либо JSON-схему и валидацию на приёмнике.
 *       </ul>
 *   <li><b>Десериализация {@code Object}.</b> Если через Redis приходит сообщение,
 *       Jackson/Java-десериализация превратит {@code data} в {@code Map}/{@code LinkedHashMap}.
 *       Клиентский код должен уметь с этим работать (или явно конвертировать через {@code
 *       ObjectMapper.convertValue}).
 *   <li><b>{@code targetPhone} в открытом виде.</b> Телефон — PII. Убедитесь, что WebSocket-канал
 *       защищён (аутентификация — см. {@code WebSocketAuthInterceptor}) и сообщения не логируются
 *       целиком в продакшене.
 *   <li><b>Нет версии протокола.</b> Если формат сообщений будет меняться, старые клиенты могут
 *       сломаться. Кандидат на добавление поля {@code version} (или версионирование через {@code
 *       type}).
 *   <li><b>{@code Serializable} без {@code serialVersionUID}.</b> Если используется
 *       Java-сериализация (например, в Redis с {@code JdkSerializationRedisSerializer}), отсутствие
 *       {@code serialVersionUID} приведёт к несовместимости при изменении класса. Либо добавьте
 *       {@code serialVersionUID}, либо перейдите на JSON-сериализацию (что предпочтительнее для
 *       WebSocket).
 * </ul>
 *
 * @param type тип сообщения; определяет формат {@code data}
 * @param targetPhone телефон получателя; {@code null} — broadcast/уточняйте в обработчике
 * @param data полезная нагрузка; не типизирована — см. договорённость по {@code type}
 */
public record WsMessageDto(String type, String targetPhone, Object data) implements Serializable {}
