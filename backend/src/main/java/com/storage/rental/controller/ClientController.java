package com.storage.rental.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.storage.rental.dto.ClientCreateDto;
import com.storage.rental.dto.ClientUpdateDto;
import com.storage.rental.dto.LoginDto;
import com.storage.rental.entity.Client;
import com.storage.rental.service.ClientService;
import com.storage.rental.service.JwtService;

/**
 * REST-контроллер клиентов: регистрация, вход, профиль.
 *
 * <p>Базовый путь — {@code /api/v1/clients}. Регистрация и вход публичны ({@code permitAll} в
 * {@code SecurityConfig}), {@code /profile} и {@code /me} требуют JWT (любой аутентифицированный
 * клиент).
 *
 * <p><b>Эндпоинты:</b>
 *
 * <ul>
 *   <li>{@code POST /api/v1/clients} — регистрация, возвращает JWT + базовые данные клиента.
 *   <li>{@code POST /api/v1/clients/login} — вход по телефону и паролю, возвращает JWT.
 *   <li>{@code PUT /api/v1/clients/profile} — обновление ФИО/email (требует JWT).
 *   <li>{@code GET /api/v1/clients/me} — текущий профиль (требует JWT).
 * </ul>
 *
 * <p><b>Как получить {@code clientId}:</b> из {@code Authentication.getPrincipal()} — {@code
 * JwtAuthenticationFilter} кладёт туда {@code Long clientId}. Каст {@code (Long)
 * authentication.getPrincipal()} корректен.
 *
 * <p><b>Осторожно (важно):</b>
 *
 * <ul>
 *   <li><b>{@code Map.of(...)} с {@code null}-значениями — NPE.</b> {@code Map.of} <b>запрещает</b>
 *       {@code null} в значениях. В {@link #registerClient}: {@code "firstName",
 *       client.getFirstName()} — <b>без проверки на {@code null}</b>. Если клиент зарегистрировался
 *       без {@code firstName} (DTO это позволяет — см. {@code ClientCreateDto}), {@code Map.of}
 *       бросит {@code NullPointerException} → <b>500</b>. Аналогично в {@link #updateProfile}:
 *       {@code "firstName"}, {@code "lastName"} — без проверки. <b>Баг</b>. В {@link #login} и
 *       {@link #getMe} проверки есть ({@code != null ? ... : ""}) — там ок.
 *   <li><b>{@code registerClient}: 400 на любую {@code RuntimeException}.</b> «Телефон занят»,
 *       «email занят» — оба 400. Семантически лучше 409 Conflict (для «уже существует»). Сейчас —
 *       единый 400; клиент не отличит «плохие данные» от «конфликт».
 *   <li><b>{@link #login}: 401 на любую {@code RuntimeException}, но <b>разные сообщения</b>.</b>
 *       «Пользователь не найден» и «Неверный пароль» — оба 401, но текст в {@code {"error": ...}}
 *       разный. Это <b>user enumeration</b>: по ответу можно определить, зарегистрирован ли
 *       телефон. Лучше единое «неверные учётные данные».
 *   <li><b>{@link #updateProfile}: 400 на любую {@code RuntimeException}.</b> «Пользователь не
 *       найден» — это 404, «email занят» — 409. Сейчас оба 400. Клиенту сложно обработать.
 *   <li><b>{@link #getMe}: 400 на {@code RuntimeException}.</b> Если клиента нет (удалён, а токен
 *       ещё жив) — 400, хотя логичнее 404/401.
 *   <li><b>Нет {@code @Valid} на {@code @RequestBody}.</b> В DTO нет Bean Validation аннотаций (см.
 *       Javadoc DTO) — поэтому валидация целиком в сервисе. Если в сервисе что-то упущено — мусор
 *       попадёт в БД. Стоит добавить аннотации в DTO + {@code @Valid} здесь.
 *   <li><b>Нет {@code @Tag}/{@code @Operation} для Swagger.</b> В OpenAPI-документации эндпоинты
 *       будут без описаний. Для внутреннего API — терпимо, но при развитии стоит добавить.
 *   <li><b>{@code registerClient} возвращает {@code token} сразу.</b> Удобно для клиента: после
 *       регистрации сразу можно пользоваться API. Это <b>осознанный дизайн</b> — регистрация =
 *       вход.
 *   <li><b>{@code getMe} возвращает {@code middleName}, а {@code registerClient}/{@code
 *       login}/{@code updateProfile} — нет.</b> Разнобой в наборе полей ответа. Клиенту приходится
 *       помнить, что где приходит. Стоит либо привести к единому виду (возвращать полный профиль
 *       везде), либо явно задокументировать.
 *   <li><b>{@code updateProfile} не возвращает {@code middleName}.</b> Клиент только что обновил
 *       отчество (если передал), а в ответе его нет — придётся дёргать {@code /me}. Мелочь, но
 *       неудобно.
 *   <li><b>Нет логирования.</b> Ни успешных входов, ни отказов. Для безопасности полезно логировать
 *       неудачные попытки входа (без пароля, разумеется).
 *   <li><b>Нет rate limiting.</b> {@code /login} можно перебирать без ограничений. Для
 *       прод-окружения стоит добавить (Spring Security + bucket4j / nginx).
 *   <li><b>{@code (Long) authentication.getPrincipal()} — без проверки на {@code null}/тип.</b>
 *       Если {@code JwtAuthenticationFilter} не сработал (например, цепочка фильтров не та), {@code
 *       authentication} будет {@code null} или {@code principal} другого типа — упадёт с {@code
 *       NPE}/{@code ClassCastException}. Для защищённых эндпоинтов {@code SecurityConfig}
 *       гарантирует, что {@code authentication} есть, но <b>тип principal</b> проверяется только в
 *       {@code JwtAuthenticationFilter} (там всегда {@code Long}). Пока — ок, но хрупко.
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/clients")
public class ClientController {

    private final ClientService clientService;
    private final JwtService jwtService;

    public ClientController(ClientService clientService, JwtService jwtService) {
        this.clientService = clientService;
        this.jwtService = jwtService;
    }

    /**
     * Регистрация нового клиента. При успехе сразу возвращает JWT (регистрация = вход).
     *
     * <p><b>Осторожно:</b> {@code Map.of} с {@code firstName} без проверки на {@code null} — NPE →
     * 500, если имя не передано. См. «Осторожно» в Javadoc класса.
     *
     * @param dto данные регистрации
     * @return 200 с {@code token}, {@code id}, {@code phone}, {@code firstName}; или 400 с {@code
     *     error}
     */
    @PostMapping
    public ResponseEntity<?> registerClient(@RequestBody ClientCreateDto dto) {
        Client client = clientService.createClient(dto);
        String token = jwtService.generateToken(client.getId(), client.getPhone());
        return ResponseEntity.ok(
                Map.of(
                        "token",
                        token,
                        "id",
                        client.getId(),
                        "phone",
                        client.getPhone(),
                        "firstName",
                        client.getFirstName() != null ? client.getFirstName() : ""));
    }

    /**
     * Вход по телефону и паролю. Возвращает JWT.
     *
     * <p><b>Осторожно:</b> разные сообщения для «не найден» и «неверный пароль» при одинаковом
     * статусе 401 — user enumeration. См. «Осторожно» в Javadoc класса.
     *
     * @param dto телефон и пароль
     * @return 200 с {@code token}, {@code id}, {@code phone}, {@code firstName}, {@code email}; или
     *     401 с {@code error}
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginDto dto) {
        Client client = clientService.authenticate(dto.phone(), dto.password());
        String token = jwtService.generateToken(client.getId(), client.getPhone());
        return ResponseEntity.ok(
                Map.of(
                        "token",
                        token,
                        "id",
                        client.getId(),
                        "phone",
                        client.getPhone(),
                        "firstName",
                        client.getFirstName() != null ? client.getFirstName() : "",
                        "email",
                        client.getEmail() != null ? client.getEmail() : ""));
    }

    /**
     * Обновление профиля (ФИО и email). Требует JWT.
     *
     * <p><b>Осторожно:</b>
     *
     * <ul>
     *   <li>{@code Map.of} с {@code firstName}/{@code lastName} без проверки на {@code null} — NPE
     *       → 500. См. «Осторожно» в Javadoc класса.
     *   <li>400 на любую {@code RuntimeException} — «не найден» и «email занят» неотличимы. См.
     *       «Осторожно» в Javadoc класса.
     * </ul>
     *
     * @param dto новые данные профиля
     * @param authentication аутентификация (principal = {@code clientId})
     * @return 200 с обновлённым профилем; или 400 с {@code error}
     */
    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(
            @RequestBody ClientUpdateDto dto, Authentication authentication) {
        Long clientId = (Long) authentication.getPrincipal();
        Client client = clientService.updateProfile(clientId, dto);
        return ResponseEntity.ok(
                Map.of(
                        "id", client.getId(),
                        "phone", client.getPhone(),
                        "firstName", client.getFirstName() != null ? client.getFirstName() : "",
                        "lastName", client.getLastName() != null ? client.getLastName() : "",
                        "email", client.getEmail() != null ? client.getEmail() : ""));
    }

    /**
     * Текущий профиль клиента. Требует JWT.
     *
     * <p><b>Осторожно:</b> 400 на {@code RuntimeException} (в т.ч. «клиент не найден») —
     * семантически лучше 404/401. См. «Осторожно» в Javadoc класса.
     *
     * @param authentication аутентификация (principal = {@code clientId})
     * @return 200 с профилем ({@code id}, {@code phone}, {@code firstName}, {@code lastName},
     *     {@code middleName}, {@code email}); или 400 с {@code error}
     */
    @GetMapping("/me")
    public ResponseEntity<?> getMe(Authentication authentication) {
        Long clientId = (Long) authentication.getPrincipal();
        Client client = clientService.getById(clientId);
        return ResponseEntity.ok(
                Map.of(
                        "id", client.getId(),
                        "phone", client.getPhone(),
                        "firstName", client.getFirstName() != null ? client.getFirstName() : "",
                        "lastName", client.getLastName() != null ? client.getLastName() : "",
                        "middleName", client.getMiddleName() != null ? client.getMiddleName() : "",
                        "email", client.getEmail() != null ? client.getEmail() : ""));
    }
}
