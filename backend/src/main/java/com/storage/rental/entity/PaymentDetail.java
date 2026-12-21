package com.storage.rental.entity;

import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.*;

/**
 * Реквизиты оплаты (таблица {@code payment_detail}).
 *
 * <p>Описывает способ/инструмент оплаты: банковскую карту, расчётный счёт и т.п. Привязывается к
 * платежам ({@link Payment}) через {@code Payment.paymentDetail} ({@code @ManyToOne} — одни
 * реквизиты могут использоваться в нескольких платежах).
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>{@link #detailType} — тип реквизитов (например, {@code "CARD"}, {@code "BANK_ACCOUNT"}).
 *       Свободная строка.
 *   <li>{@link #validUntil} — срок действия (для карт). Для счетов может быть {@code null}.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>Безопасность.</b> Класс называется «детали оплаты», но в нём нет явного разделения на
 *       «безопасные» (маска карты, банк) и «чувствительные» (полный номер, CVV) данные. Если сюда
 *       попадут полные реквизиты карты — это нарушение PCI DSS. Убедитесь, что храните только
 *       маскированные/токенизированные значения, либо переименуйте/ограничьте использование.
 *   <li>{@link #detailType} — свободная строка без справочника. Опечатки ломают выборки. Кандидат
 *       на справочник/enum.
 *   <li>{@link #account} и {@link #bank} не имеют ограничений длины ({@code length} по умолчанию
 *       255) и необязательны. Для длинных значений (например, IBAN) 255 хватает, но стоит
 *       зафиксировать формат.
 *   <li>{@link #validUntil} — {@code LocalDateTime}, хотя для срока действия карты обычно
 *       достаточно {@code YearMonth}/{@code LocalDate}. Учитывайте при сравнении «истекла ли
 *       карта».
 *   <li>Имя таблицы — {@code payment_detail} (единственное число), в отличие от остальных сущностей
 *       во множественном. Мелочь, но учитывайте в ручных SQL.
 *   <li>{@link #equals} / {@link #hashCode} по {@code id} — транзиентные объекты с {@code id ==
 *       null} равны. Не используйте в коллекциях до персиста.
 * </ul>
 */
@Entity
@Table(name = "payment_detail")
public class PaymentDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "detail_type")
    private String detailType;

    private String account;

    private String bank;

    @Column(name = "valid_until")
    private LocalDateTime validUntil;

    public PaymentDetail() {}

    public PaymentDetail(
            Long id, String detailType, String account, String bank, LocalDateTime validUntil) {
        this.id = id;
        this.detailType = detailType;
        this.account = account;
        this.bank = bank;
        this.validUntil = validUntil;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDetailType() {
        return detailType;
    }

    public void setDetailType(String detailType) {
        this.detailType = detailType;
    }

    public String getAccount() {
        return account;
    }

    public void setAccount(String account) {
        this.account = account;
    }

    public String getBank() {
        return bank;
    }

    public void setBank(String bank) {
        this.bank = bank;
    }

    public LocalDateTime getValidUntil() {
        return validUntil;
    }

    public void setValidUntil(LocalDateTime validUntil) {
        this.validUntil = validUntil;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PaymentDetail that = (PaymentDetail) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
