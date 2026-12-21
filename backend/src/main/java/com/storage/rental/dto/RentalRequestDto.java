package com.storage.rental.dto;

/**
 * Запрос клиента на аренду юнита.
 *
 * <p>Контракт API подачи заявки на аренду. Маппится в {@code Request} (тип — «аренда», статус —
 * начальный) и, вероятно, в {@code Payment} / {@code Agreement} в {@code StorageService} / {@code
 * ClientService}.
 *
 * <p><b>Итоговая сумма НЕ передаётся клиентом.</b> Она считается на сервере: {@code
 * StorageService.createRentalRequest} находит тариф для текущего месяца ({@code
 * Tariff.monthlyPrice}) и умножает на {@code months}. См. {@code docs/review.md} #1.
 *
 * <p><b>Ожидаемые значения:</b>
 *
 * <ul>
 *   <li>{@code unitId} — <b>обязателен</b>, идентификатор юнита ({@code StorageUnit.id}). Юнит
 *       должен существовать — проверка в сервисе.
 *   <li>{@code months} — <b>обязателен</b>, срок аренды в месяцах. Должен быть положительным —
 *       проверка в сервисе.
 *   <li>{@code paymentType} — <b>обязателен</b>, способ оплаты (свободная строка, например {@code
 *       "CARD"}, {@code "CASH"}).
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>Нет Bean Validation аннотаций</b> — валидация в сервисе. Стоит добавить
 *       {@code @NotNull}/{@code @Positive} (см. #36).
 *   <li><b>Нет {@code clientId}.</b> Клиент определяется по аутентификации (JWT из заголовка), не
 *       из тела запроса — это правильно.
 *   <li><b>Нет даты начала аренды.</b> Подразумевается «сейчас» — текущий месяц для расчёта суммы.
 *       Если когда-то понадобится «начать с конкретной даты» — добавить поле.
 * </ul>
 *
 * @param unitId идентификатор юнита; обязателен
 * @param months срок аренды в месяцах; обязателен, {@code > 0}
 * @param paymentType способ оплаты; обязателен, свободная строка
 */
public record RentalRequestDto(Long unitId, Integer months, String paymentType) {}
