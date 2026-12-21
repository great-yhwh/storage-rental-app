package com.storage.rental.entity;

import java.util.Objects;

import jakarta.persistence.*;

/**
 * Справочник периодов (таблица {@code periods}) — месяцы года в формате {@code "01".."12"}.
 * Используется для тарификации и расчёта платежей по месяцам (см. {@code Tariff}, {@code Payment},
 * {@code PaymentDetail}).
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>Связь с тарифами/платежами — через соответствующие поля в {@code Tariff} / {@code
 *       PaymentDetail}.
 *   <li>Значение {@link #month} — <b>строка из 2 символов</b> с ведущим нулём: {@code "01"}, {@code
 *       "02"}, ..., {@code "12"}. Формат важен: {@code "1"} и {@code "01"} — разные значения, поиск
 *       по {@code "1"} не найдёт {@code "01"}.
 *   <li>Инвариант {@code "01" <= month <= "12"} на уровне сущности не проверяется — корректность
 *       обеспечивается сидом/миграцией.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li>{@link #equals} / {@link #hashCode} по {@code id} — транзиентные объекты с {@code id ==
 *       null} равны, не используйте в коллекциях до персиста.
 *   <li>{@code month} не уникален на уровне БД — дубли месяца сломают расчёты по {@code
 *       findByMonth(...)}. При добавлении записей проверяйте уникальность.
 *   <li>Имя таблицы ({@code periods}) не совпадает с именем класса в snake_case ({@code period}) —
 *       учитывайте в ручных SQL.
 * </ul>
 */
@Entity
@Table(name = "periods")
public class Period {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 2, nullable = false)
    private String month;

    public Period() {}

    public Period(Long id, String month) {
        this.id = id;
        this.month = month;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMonth() {
        return month;
    }

    public void setMonth(String month) {
        this.month = month;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Period period = (Period) o;
        return Objects.equals(id, period.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
