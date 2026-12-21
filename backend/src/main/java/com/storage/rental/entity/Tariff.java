package com.storage.rental.entity;

import java.util.Objects;

import jakarta.persistence.*;

/**
 * Тариф аренды (таблица {@code tariffs}).
 *
 * <p>Задаёт цену за месяц хранения в разрезе периода (см. {@link Period}) — например, сезонный
 * тариф: зимой дороже, летом дешевле. Привязывается к юниту/заявке и используется при расчёте
 * платежей ({@code Payment}, {@code PaymentDetail}).
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>Цена — {@link #monthlyPrice} (целое число, <b>не</b> {@code BigDecimal}). Валюту и единицы
 *       (рубли? копейки?) уточняйте в сервисе расчёта — в сущности это не зафиксировано.
 *   <li>{@link #period} — {@code @ManyToOne} с {@code LAZY}: доступ к периоду вне активной
 *       транзакции/сессии вызовет {@code LazyInitializationException}. Если тариф отдаётся в DTO из
 *       контроллера — либо загружайте период явно ({@code join fetch} / {@code @EntityGraph}), либо
 *       маппьте в DTO внутри транзакции сервиса.
 *   <li>Создание/изменение тарифов — через админку / {@code StorageService} (см. контроллеры).
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li>{@code monthlyPrice} — {@code Integer}. Для денег это потенциально проблемно: нет дробной
 *       части и легко получить переполнение/округление. Если появятся копейки/проценты — переходите
 *       на {@code BigDecimal}.
 *   <li>{@link #name} не уникален — два тарифа с одинаковым названием допустимы. Если на имя
 *       завязана логика поиска, это риск.
 *   <li>{@link #period} необязателен ({@code nullable} по умолчанию) — тариф может существовать без
 *       привязки к периоду. Учитывайте это при расчётах (проверяйте на {@code null}).
 *   <li>{@link #equals} / {@link #hashCode} по {@code id} — транзиентные объекты с {@code id ==
 *       null} равны. Не используйте в коллекциях до персиста.
 * </ul>
 */
@Entity
@Table(name = "tariffs")
public class Tariff {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "period_id")
    private Period period;

    @Column(length = 50, nullable = false)
    private String name;

    /**
     * Цена за месяц хранения. Обязательна. Целое число — валюта/единицы (рубли, копейки)
     * определяются в сервисе.
     */
    @Column(name = "monthly_price", nullable = false)
    private Integer monthlyPrice;

    @Column(columnDefinition = "TEXT")
    private String description;

    public Tariff() {}

    public Tariff(Long id, Period period, String name, Integer monthlyPrice, String description) {
        this.id = id;
        this.period = period;
        this.name = name;
        this.monthlyPrice = monthlyPrice;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Period getPeriod() {
        return period;
    }

    public void setPeriod(Period period) {
        this.period = period;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getMonthlyPrice() {
        return monthlyPrice;
    }

    public void setMonthlyPrice(Integer monthlyPrice) {
        this.monthlyPrice = monthlyPrice;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Tariff tariff = (Tariff) o;
        return Objects.equals(id, tariff.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
