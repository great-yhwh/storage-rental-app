package com.storage.rental.entity;

import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.*;

/**
 * Договор аренды (таблица {@code agreements}).
 *
 * <p>Фиксирует факт передачи юнита ({@link StorageUnit}) клиенту ({@link Client}) на срок с {@link
 * #startDate} по {@link #endDate}. К договору привязаны платежи ({@link Payment}).
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>{@link #number} — уникальный номер договора ({@code unique = true}). Обратите внимание:
 *       поле <b>не {@code nullable = false}</b> — теоретически можно сохранить договор без номера,
 *       но не два договора с одинаковым непустым номером.
 *   <li>{@link #status} — <b>свободная строка</b>, а не сущность/enum (в отличие от {@code
 *       Request.status}). Возможные значения (например, {@code "ACTIVE"}, {@code "CLOSED"})
 *       определяются кодом сервиса. При добавлении нового статуса проверьте, что он не конфликтует
 *       со строковыми сравнениями.
 *   <li>Даты начала/окончания — {@code LocalDateTime}, а не {@code LocalDate}. Это значит, что в БД
 *       хранится и время. Если время не имеет смысла для договора (обычно достаточно даты), будьте
 *       аккуратны при сравнениях и отображении.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li>{@link #status} — строковый, без валидации и без справочника. Опечатка в статусе приведёт к
 *       тому, что договор «не попадёт» в выборки по статусу. Кандидат на вынесение в справочник
 *       (как {@code RequestStatus}).
 *   <li>{@link #number}: {@code unique = true} без {@code nullable = false}. В большинстве СУБД
 *       допускается несколько {@code NULL} при уникальном индексе, но поведение зависит от движка —
 *       проверьте.
 *   <li>{@link #client} и {@link #storageUnit} — {@code LAZY}, оба необязательны. Договор без
 *       клиента/юнита — вероятно, ошибка данных; проверяйте в сервисе.
 *   <li>{@link #endDate} может быть {@code null} для бессрочных договоров — логика расчёта/закрытия
 *       должна это учитывать.
 *   <li>{@link #equals} / {@link #hashCode} по {@code id} — транзиентные объекты с {@code id ==
 *       null} равны. Не используйте в коллекциях до персиста.
 * </ul>
 */
@Entity
@Table(name = "agreements")
public class Agreement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_id")
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "unit_id")
    private StorageUnit storageUnit;

    @Column(length = 10, unique = true)
    private String number;

    @Column(name = "start_date")
    private LocalDateTime startDate;

    @Column(name = "end_date")
    private LocalDateTime endDate;

    /**
     * Статус договора — свободная строка (например, {@code "ACTIVE"}, {@code "CLOSED"}). Не
     * справочник и не enum — значения определяются кодом сервиса.
     */
    @Column(length = 20)
    private String status;

    public Agreement() {}

    public Agreement(
            Long id,
            Client client,
            StorageUnit storageUnit,
            String number,
            LocalDateTime startDate,
            LocalDateTime endDate,
            String status) {
        this.id = id;
        this.client = client;
        this.storageUnit = storageUnit;
        this.number = number;
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Client getClient() {
        return client;
    }

    public void setClient(Client client) {
        this.client = client;
    }

    public StorageUnit getStorageUnit() {
        return storageUnit;
    }

    public void setStorageUnit(StorageUnit storageUnit) {
        this.storageUnit = storageUnit;
    }

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    public LocalDateTime getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
    }

    public LocalDateTime getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDateTime endDate) {
        this.endDate = endDate;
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
        Agreement agreement = (Agreement) o;
        return Objects.equals(id, agreement.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
