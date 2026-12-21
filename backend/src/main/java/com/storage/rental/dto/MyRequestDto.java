package com.storage.rental.dto;

import java.time.LocalDateTime;

/**
 * Представление заявки для клиента («мои брони»).
 *
 * <p>Денормализованный DTO: собирает в одном объекте данные из {@code Request} + {@code
 * StorageUnit} + {@code Address} + первое медиа юнита. Предназначен для отдачи в UI/мобильное
 * приложение (список и детали заявки), чтобы клиенту не делать несколько запросов.
 *
 * <p><b>Поля:</b>
 *
 * <ul>
 *   <li>{@code id} — идентификатор заявки ({@code Request.id}).
 *   <li>{@code statusCode}, {@code statusName} — код и имя статуса из {@code RequestStatus}. Код —
 *       для логики/цветовой индикации на клиенте, имя — для отображения.
 *   <li>{@code createdAt} — момент создания заявки.
 *   <li>{@code unitId}, {@code unitNumber}, {@code unitArea} — данные юнита ({@code StorageUnit}).
 *   <li>{@code addressCity}, {@code addressStreet}, {@code addressBlock}, {@code addressStroenie} —
 *       адрес юнита ({@code Address}) в «плоском» виде. {@code block}/{@code stroenie} могут быть
 *       {@code null} — в сущности они необязательны.
 *   <li>{@code imageUrl} — URL главного изображения юнита (вероятно, первое медиа из {@code
 *       StorageUnit.media}). Может быть {@code null}, если медиа у юнита нет.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>{@code imageUrl} — «первое медиа» неявно.</b> В {@code StorageUnitMedia} нет {@code
 *       sortOrder} — порядок определяется порядком вставки/загрузки. «Главное» фото не
 *       зафиксировано. Если на витрине важен порядок — это нужно обеспечивать сортировкой в
 *       запросе/сервисе.
 *   <li><b>Плоский адрес.</b> Если в будущем понадобится полный адрес (индекс, регион), DTO
 *       придётся расширять. Пока хватает 4 полей — ок, но следите за консистентностью с {@code
 *       Address}.
 *   <li><b>{@code unitArea} — {@code Integer}</b>, как и в сущности. Единицы измерения (кв. м) в
 *       DTO не зафиксированы — клиент должен знать их из контекста/документации API.
 *   <li><b>Нет {@code processedAt} и {@code type}.</b> Если клиенту нужно показывать тип заявки
 *       (аренда/продление/расторжение) или дату обработки — DTO придётся расширить. Сейчас, судя по
 *       составу, это представление именно «мои заявки» для списка.
 *   <li><b>Денормализация.</b> При изменении адреса/юнита старые заявки в этом DTO покажут
 *       актуальные данные (не «исторические»). Если нужна история «как было на момент заявки» — это
 *       отдельная задача (снимки/версионирование).
 *   <li>{@code totalAmount} — сумма заявки, рассчитанная на сервере ({@code Tariff.monthlyPrice ×
 *       months}). Хранится в {@code RequestProperty("totalAmount")} как строка — отдаём строкой
 *       (чтобы не терять точность и совпадать с БД). Может быть {@code null}, если свойство
 *       отсутствует (старые заявки до рефакторинга #1).
 * </ul>
 *
 * @param id идентификатор заявки
 * @param statusCode код статуса (для логики на клиенте)
 * @param statusName имя статуса (для отображения)
 * @param createdAt момент создания заявки
 * @param unitId идентификатор юнита
 * @param unitNumber номер юнита
 * @param unitArea площадь юнита (кв. м)
 * @param addressCity город адреса юнита
 * @param addressStreet улица адреса юнита
 * @param addressBlock дом/корпус; может быть {@code null}
 * @param addressStroenie строение; может быть {@code null}
 * @param imageUrl URL главного изображения юнита; может быть {@code null}
 * @param totalAmount сумма заявки
 */
public record MyRequestDto(
        Long id,
        String statusCode,
        String statusName,
        LocalDateTime createdAt,
        Long unitId,
        String unitNumber,
        Integer unitArea,
        String addressCity,
        String addressStreet,
        String addressBlock,
        String addressStroenie,
        String imageUrl,
        String totalAmount,
        Integer months) {}
