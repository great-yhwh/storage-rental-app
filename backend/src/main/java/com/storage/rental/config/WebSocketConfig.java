package com.storage.rental.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

import com.storage.rental.websocket.StorageWebSocketHandler;

/**
 * Конфигурация WebSocket: регистрирует обработчик {@link StorageWebSocketHandler} на эндпоинте
 * {@code /ws}.
 *
 * <p>Рукопожатие (handshake) проходит через {@link WebSocketAuthInterceptor} — JWT-токен в
 * query-параметре {@code token}. Без валидного токена соединение не устанавливается.
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>Клиент подключается к {@code ws(s)://<host>/ws?token=<JWT>}.
 *   <li>После подключения сервер шлёт {@code {"type":"CONNECTED", ...}} (см. {@code
 *       StorageWebSocketHandler.afterConnectionEstablished}).
 *   <li>Дальше сервер присылает события через {@code StorageWebSocketHandler.sendBroadcast} /
 *       {@code sendToUser} — но <b>только если доставка через Redis Pub/Sub работает</b> (см.
 *       «Осторожно» и Javadoc {@code RedisConfig}).
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>{@code setAllowedOrigins("*")}</b> — в коде уже стоит комментарий «в проде ограничить».
 *       Это <b>действительно нужно</b>: без ограничения любой сайт может инициировать WS-соединение
 *       от имени пользователя (если у него есть валидный токен). На проде — указать конкретные
 *       домены клиента.
 *   <li><b>Только один эндпоинт {@code /ws}.</b> Нет отдельного эндпоинта для админки/отладки — ок
 *       для текущих потребностей.
 *   <li><b>Нет настройки таймаутов/буферов.</b> По умолчанию Spring WebSocket использует разумные
 *       значения. Если понадобятся большие сообщения/долгие сессии — настраивать через {@code
 *       ServletServerContainerFactoryBean} или {@code WebSocketHandlerDecorator}. Сейчас — дефолты.
 *   <li><b>{@code @EnableWebSocket}.</b> Включает поддержку WebSocket. Нужен, иначе {@code
 *       registerWebSocketHandlers} не будет вызван.
 *   <li><b>Транспорт — SockJS не подключён.</b> Только «сырой» WebSocket. Если целевой клиент —
 *       браузер с ограничениями (корпоративные прокси, старые браузеры), может понадобиться
 *       SockJS-fallback. Для мобильного приложения — не нужно.
 * </ul>
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final StorageWebSocketHandler storageWebSocketHandler;
    private final WebSocketAuthInterceptor webSocketAuthInterceptor;

    public WebSocketConfig(
            StorageWebSocketHandler storageWebSocketHandler,
            WebSocketAuthInterceptor webSocketAuthInterceptor) {
        this.storageWebSocketHandler = storageWebSocketHandler;
        this.webSocketAuthInterceptor = webSocketAuthInterceptor;
    }

    /**
     * Регистрирует {@link StorageWebSocketHandler} на {@code /ws} с JWT-интерсептором.
     *
     * <p><b>Осторожно:</b> {@code setAllowedOrigins("*")} — широко открыто, ограничить на проде.
     * См. Javadoc класса.
     */
    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(storageWebSocketHandler, "/ws")
                .addInterceptors(webSocketAuthInterceptor)
                .setAllowedOrigins("*"); // в проде ограничить
    }
}
