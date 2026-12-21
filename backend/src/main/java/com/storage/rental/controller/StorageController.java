package com.storage.rental.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.storage.rental.dto.MyRequestDto;
import com.storage.rental.dto.RentalRequestDto;
import com.storage.rental.entity.Request;
import com.storage.rental.entity.StorageUnit;
import com.storage.rental.service.StorageService;

/**
 * REST-контроллер витрины и заявок: список доступных юнитов, детали юнита, подача заявки на аренду,
 * «мои заявки».
 *
 * <p>Базовый путь — {@code /api/v1/storage}. Публичные эндпоинты ({@code permitAll} в {@code
 * SecurityConfig}):
 *
 * <ul>
 *   <li>{@code GET /available} — список опубликованных юнитов;
 *   <li>{@code GET /units/{id}} — детали юнита.
 * </ul>
 *
 * Защищённые (требуют JWT):
 *
 * <ul>
 *   <li>{@code POST /requests} — подача заявки на аренду;
 *   <li>{@code GET /my-requests} — список заявок клиента.
 * </ul>
 *
 * <p><b>Осторожно (важно):</b>
 *
 * <ul>
 *   <li><b>Нет обработки исключений.</b> В отличие от {@code ClientController}, здесь нет {@code
 *       try/catch} — {@code RuntimeException} из {@code StorageService} (например, «Бокс не
 *       найден», «Статус NEW не найден в БД») <b>пробрасывается наружу → 500</b> с техническим
 *       телом (Spring Boot по умолчанию отдаёт JSON с trace только в dev, в prod — пустое тело).
 *       Клиент не понимает, что произошло. Нужен {@code @ControllerAdvice} /
 *       {@code @ExceptionHandler} с маппингом на 4xx.
 *   <li><b>{@link #getAvailableUnits} и {@link #getUnitById} возвращают сущность {@code
 *       StorageUnit} целиком.</b> В JSON уйдут: {@code address} (со своими медиа), {@code media}
 *       (юнита), {@code isPublished}, {@code number}, {@code area}. Это <b>может быть избыточно</b>
 *       для витрины и <b>потенциально небезопасно</b> (раскрывает внутренние id, структуру). Для
 *       публичного API лучше отдавать DTO (например, {@code UnitDto}) с полями, которые реально
 *       нужны клиенту. Сейчас — сущность как есть.
 *   <li><b>{@link #getUnitById} — публичный.</b> Путь {@code /api/v1/storage/units/**} в {@code
 *       permitAll} — доступен без JWT. Это <b>осознанно</b> (витрина), но значит: любой может
 *       перебирать id юнитов и смотреть их детали. Если юниты скрытые ({@code isPublished = false})
 *       тоже доступны по id — это <b>утечка</b>: клиент может увидеть скрытый юнит, зная его id. В
 *       {@code StorageService.getUnitById} проверки {@code isPublished} <b>нет</b>. См. Javadoc
 *       {@code StorageService}.
 *   <li><b>{@code POST /requests}:</b> сумма аренды считается на сервере ({@code
 *       Tariff.monthlyPrice × months} по тарифу текущего месяца). Клиент сумму не передаёт. См.
 *       Javadoc {@code StorageService}.
 *   <li><b>{@code POST /requests} — нет проверки, что юнит свободен/опубликован.</b> См. Javadoc
 *       {@code StorageService}.
 *   <li><b>{@code POST /requests}: {@code auth.getPrincipal()} без проверки.</b> Для защищённых
 *       эндпоинтов {@code SecurityConfig} гарантирует аутентификацию, но если цепочка фильтров
 *       изменится — {@code auth} может быть {@code null}. Сейчас — ок, но хрупко.
 *   <li><b>Нет {@code @Valid} на {@code @RequestBody RentalRequestDto}.</b> В DTO нет Bean
 *       Validation аннотаций — валидация в сервисе. Если в сервисе упущено (например, {@code months
 *       <= 0}) — мусор попадёт в заявку.
 *   <li><b>{@code RentalRequestDto} не содержит даты начала аренды.</b> См. Javadoc DTO — поле либо
 *       забыли, либо подразумевается «сейчас».
 *   <li><b>Нет {@code @Tag}/{@code @Operation} для Swagger.</b> См. Javadoc {@code
 *       ClientController}.
 *   <li><b>{@code GET /my-requests} использует кэш из {@code StorageService}.</b> Из-за проблемы с
 *       {@code StringRedisSerializer} (см. Javadoc {@code RedisConfig}) кэш <b>молча не
 *       работает</b> — каждый запрос идёт в БД. См. Javadoc {@code StorageService}.
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/storage")
public class StorageController {

    private final StorageService storageService;

    public StorageController(StorageService storageService) {
        this.storageService = storageService;
    }

    /**
     * Список опубликованных юнитов для витрины. Публичный.
     *
     * <p><b>Осторожно:</b> возвращает сущность {@code StorageUnit} целиком (включая {@code address}
     * и {@code media}) — см. «Осторожно» в Javadoc класса. Имя «available» не соответствует
     * фильтру: запрос — {@code findAllByIsPublishedTrue}, т.е. «опубликованные», а не «свободные».
     *
     * @return список юнитов (пустой, если нет опубликованных)
     */
    @GetMapping("/available")
    public List<StorageUnit> getAvailableUnits() {
        return storageService.getAvailableUnits();
    }

    /**
     * Детали юнита по id. Публичный.
     *
     * <p><b>Осторожно:</b>
     *
     * <ul>
     *   <li>Возвращает сущность целиком — см. «Осторожно» в Javadoc класса.
     *   <li>Нет проверки {@code isPublished} — скрытый юнит доступен по id. См. «Осторожно» в
     *       Javadoc класса.
     *   <li>Если юнит не найден — {@code RuntimeException} → 500. См. «Осторожно» в Javadoc класса.
     * </ul>
     *
     * @param id идентификатор юнита
     * @return юнит
     */
    @GetMapping("/units/{id}")
    public StorageUnit getUnitById(@PathVariable Long id) {
        return storageService.getUnitById(id);
    }

    /**
     * Создаёт заявку на аренду юнита. Требует JWT.
     *
     * <p><b>Осторожно:</b>
     *
     * <ul>
     *   <li>Сумма считается на сервере: {@code Tariff.monthlyPrice × months} по тарифу текущего
     *       месяца. Клиент {@code totalAmount} не передаёт — см. {@code RentalRequestDto}.
     *   <li>Проверки юнита: не найден / не опубликован → 404; занят (есть активная заявка
     *       APPROVED/PAID/ACTIVE) → 409. в Javadoc класса.
     * </ul>
     *
     * @param dto данные заявки
     * @param auth аутентификация (principal = {@code clientId})
     * @return сохранённая заявка
     */
    @PostMapping("/requests")
    public Request createRequest(@RequestBody RentalRequestDto dto, Authentication auth) {
        Long clientId = (Long) auth.getPrincipal();
        return storageService.createRentalRequest(clientId, dto);
    }

    /**
     * Список заявок клиента в виде {@code MyRequestDto}. Требует JWT.
     *
     * <p><b>Осторожно:</b> кэш в {@code StorageService} молча не работает (см. Javadoc {@code
     * RedisConfig}) — каждый запрос идёт в БД.
     *
     * @param authentication аутентификация (principal = {@code clientId})
     * @return список заявок (пустой, если заявок нет)
     */
    @GetMapping("/my-requests")
    public List<MyRequestDto> getMyRequests(Authentication authentication) {
        Long clientId = (Long) authentication.getPrincipal();
        return storageService.getMyRequests(clientId);
    }
}
