package com.storage.rental.entity;

import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.*;

/**
 * Платёж по договору (таблица {@code payments}).
 *
 * <p>Фиксирует факт оплаты (или плановый платёж) в рамках договора ({@link Agreement}). Может
 * ссылаться на реквизиты оплаты ({@link PaymentDetail}) — например, карту/счёт, с которого платили.
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>{@link #amount} — сумма в целых единицах (рубли, предположительно). Валюта в сущности не
 *       зафиксирована; уточняйте в сервисе.
 *   <li>{@link #paymentType} — способ оплаты (например, {@code "CARD"}, {@code "CASH"}, {@code
 *       "BANK_TRANSFER"}). Свободная строка.
 *   <li>{@link #status} — статус платежа (например, {@code "PENDING"}, {@code "PAID"}, {@code
 *       "FAILED"}). Свободная строка.
 *   <li>{@link #paidAt} — момент фактической оплаты. Для плановых/неоплаченных платежей может быть
 *       {@code null}.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>Связь с {@link PaymentDetail} — {@code @ManyToOne}, а не {@code @OneToOne}.</b> Это
 *       значит, что одни и те же реквизиты могут использоваться в нескольких платежах (что логично
 *       для сохранённой карты). Но обратная сторона — при удалении платежа реквизиты не удаляются
 *       (нет {@code orphanRemoval}) и могут остаться «висеть». Продумайте политику очистки.
 *   <li>{@link #status} и {@link #paymentType} — свободные строки без справочников и валидации.
 *       Опечатки → «пропавшие» платежи в выборках. Кандидаты на вынесение в справочники/enum.
 *   <li>{@link #amount} — {@code Integer}. Для денег это потенциально проблемно (нет копеек/дробной
 *       части, риск переполнения при больших суммах). Если появятся копейки — переходите на {@code
 *       BigDecimal}.
 *   <li>{@link #agreement} — {@code LAZY} и необязателен. Платёж без договора — вероятно, ошибка
 *       данных; проверяйте в сервисе.
 *   <li>{@link #equals} / {@link #hashCode} по {@code id} — транзиентные объекты с {@code id ==
 *       null} равны. Не используйте в коллекциях до персиста.
 * </ul>
 */
@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agreement_id")
    private Agreement agreement;

    /**
     * Реквизиты оплаты (карта/счёт). {@code LAZY}. {@code @ManyToOne} — одни реквизиты могут
     * использоваться в нескольких платежах.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_detail_id")
    private PaymentDetail paymentDetail;

    private Integer amount;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "payment_type", length = 30)
    private String paymentType;

    @Column(length = 30)
    private String status;

    public Payment() {}

    public Payment(
            Long id,
            Agreement agreement,
            PaymentDetail paymentDetail,
            Integer amount,
            LocalDateTime paidAt,
            String paymentType,
            String status) {
        this.id = id;
        this.agreement = agreement;
        this.paymentDetail = paymentDetail;
        this.amount = amount;
        this.paidAt = paidAt;
        this.paymentType = paymentType;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Agreement getAgreement() {
        return agreement;
    }

    public void setAgreement(Agreement agreement) {
        this.agreement = agreement;
    }

    public PaymentDetail getPaymentDetail() {
        return paymentDetail;
    }

    public void setPaymentDetail(PaymentDetail paymentDetail) {
        this.paymentDetail = paymentDetail;
    }

    public Integer getAmount() {
        return amount;
    }

    public void setAmount(Integer amount) {
        this.amount = amount;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public String getPaymentType() {
        return paymentType;
    }

    public void setPaymentType(String paymentType) {
        this.paymentType = paymentType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Payment payment = (Payment) o;
        return Objects.equals(id, payment.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
