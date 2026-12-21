package com.storage.rental.config;

import java.util.Map;

import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

import com.storage.rental.service.JwtService;

/**
 * Интерсептор рукопожатия WebSocket: аутентификация по JWT-токену из query-параметра {@code token}.
 *
 * <p>Проверяет токен при установке соединения. При успехе кладёт в {@code attributes} сессии:
 *
 * <ul>
 *   <li>{@code "phone"} — телефон клиента (из {@code subject} токена);
 *   <li>{@code "token"} — сам токен (на случай отладки/перепроверки).
 * </ul>
 *
 * Эти атрибуты потом читает {@link StorageWebSocketHandler} в {@code afterConnectionEstablished} /
 * {@code afterConnectionClosed}, чтобы привязать сессию к телефону и зарегистрировать/удалить её в
 * Redis.
 *
 * <p><b>Почему токен в query-параметре, а не в заголовке?</b> Браузерный WebSocket API <b>не
 * позволяет</b> задавать произвольные заголовки при установке соединения — только подпротоколы и
 * cookies. Поэтому стандартный приём — передавать токен в query-параметре ({@code
 * /ws?token=<JWT>}). Для мобильных приложений это тоже удобно (единый способ для всех клиентов).
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>Токен в query-параметре — это утечка через логи.</b> URL с токеном попадает в
 *       access-логи сервера, логи прокси/балансировщика, историю браузера (если клиент — браузер).
 *       Это <b>известный компромисс WebSocket</b>, но стоит:
 *       <ul>
 *         <li>исключить {@code /ws} из access-логов (или маскировать {@code token} в логах);
 *         <li>использовать короткоживущий токен именно для WS (отдельный TTL), либо одноразовый
 *             ticket-эндпоинт;
 *         <li>на проде — только {@code wss://} (TLS), чтобы токен не ушёл в открытом виде.
 *       </ul>
 *   <li><b>{@code beforeHandshake} возвращает {@code false} при любой ошибке</b> — невалидный
 *       токен, отсутствие токена, исключение при парсинге. Клиент получит <b>отказ рукопожатия</b>
 *       (HTTP 403 на upgrade-запрос). Это корректно, но клиенту не приходит явной причины — стоит
 *       логировать отказ на сервере (сейчас логирования нет).
 *   <li><b>{@code extractPhone} вызывается ДО {@code isTokenValid}.</b> Порядок в коде: сначала
 *       {@code extractPhone(token)}, потом {@code isTokenValid(token)}. Оба метода парсят токен
 *       заново (двойная работа), но главное — если токен невалиден, {@code extractPhone} бросит
 *       исключение <b>до</b> проверки. Оно ловится общим {@code catch}, так что поведение
 *       корректное, но <b>лишний парсинг</b>. Лучше сначала {@code isTokenValid}, потом {@code
 *       extractPhone}.
 *   <li><b>{@code attributes.put("token", token)}.</b> Токен хранится в атрибутах сессии. Если
 *       сессия живёт долго — токен «висит» в памяти. Не критично (он и так в query-параметре), но
 *       если понадобится — можно убрать, оставив только {@code phone}.
 *   <li><b>Нет проверки, что клиент ещё существует/активен.</b> После удаления/блокировки клиента
 *       его JWT продолжает работать до истечения срока (см. Javadoc {@code JwtService}). Для WS это
 *       значит: клиент может подключиться, даже если его учётка удалена (пока токен не истёк). Если
 *       критично — добавляйте проверку через {@code ClientRepository}/ {@code
 *       ClientService.getById}.
 *   <li><b>{@code afterHandshake} пустой.</b> Здесь можно было бы логировать успешное подключение
 *       (сейчас логирование — в {@code StorageWebSocketHandler.afterConnectionEstablished}, что
 *       нормально).
 *   <li><b>Нет проверки, что токен — именно access-токен клиента.</b> Если в будущем появятся
 *       токены админов или сервисные токены с тем же ключом подписи — этот интерсептор примет любой
 *       валидный. Стоит проверять claim (например, {@code role = CLIENT}) или {@code aud = ws}.
 * </ul>
 */
@Component
public class WebSocketAuthInterceptor implements HandshakeInterceptor {

    private final JwtService jwtService;

    public WebSocketAuthInterceptor(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    /**
     * Проверяет JWT из query-параметра {@code token}.
     *
     * <p>При успехе кладёт {@code phone} и {@code token} в {@code attributes} сессии. При любой
     * ошибке возвращает {@code false} — рукопожатие отклоняется.
     *
     * <p><b>Осторожно:</b> {@code extractPhone} вызывается до {@code isTokenValid} — лишний парсинг
     * токена. См. Javadoc класса.
     *
     * @param request HTTP-запрос рукопожатия
     * @param response HTTP-ответ
     * @param wsHandler обработчик WebSocket
     * @param attributes атрибуты сессии (сюда кладётся {@code phone})
     * @return {@code true}, если токен валиден; иначе {@code false}
     */
    @Override
    public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes) {

        String token =
                UriComponentsBuilder.fromUri(request.getURI())
                        .build()
                        .getQueryParams()
                        .getFirst("token");

        if (token == null || token.isBlank()) {
            return false;
        }

        try {
            String phone = jwtService.extractPhone(token);
            boolean valid = jwtService.isTokenValid(token);

            if (!valid) {
                return false;
            }

            attributes.put("phone", phone);
            attributes.put("token", token);
            return true;

        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Exception exception) {}
}
