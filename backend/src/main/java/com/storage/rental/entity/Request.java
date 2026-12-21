package com.storage.rental.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.persistence.*;

/**
 * Заявка клиента (таблица {@code requests}).
 *
 * <p>Центральная сущность домена: фиксирует обращение клиента ({@link Client}) по поводу
 * конкретного юнита ({@link StorageUnit}) — аренда, продление, расторжение и т.п. (тип — {@link
 * RequestType}), с текущим состоянием ({@link RequestStatus}).
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>Жизненный цикл: создаётся клиентом ({@link #createdAt}), обрабатывается админом ({@link
 *       #processedAt}). Оба поля <b>выставляются вручную</b> в сервисе — {@code @PrePersist} здесь
 *       нет (в отличие от {@code AdminUser.createdAt}).
 *   <li>Доп. параметры заявки (произвольные key-value) хранятся в {@link #properties}. Добавляйте
 *       их через {@link #addProperty(String, String)} — он сам создаёт {@link RequestProperty},
 *       привязывает к заявке и добавляет в коллекцию.
 *   <li>Все {@code @ManyToOne} — {@code LAZY}. Если заявка отдаётся в DTO из контроллера — маппьте
 *       в DTO внутри транзакции сервиса или используйте {@code @EntityGraph} / {@code join fetch},
 *       иначе получите {@code LazyInitializationException}.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>Нет {@code @PrePersist} для {@link #createdAt}.</b> Легко забыть выставить — запись
 *       уйдёт с {@code null}. Проверьте, что сервис всегда проставляет {@code createdAt} при
 *       создании.
 *   <li><b>Нет {@code removeProperty(...)} / {@code setProperties}</b> для управления коллекцией.
 *       {@link #addProperty} есть, а обратного метода нет — при необходимости удаления свойства
 *       придётся работать с коллекцией напрямую, не забывая про {@code orphanRemoval}.
 *   <li>{@link #status} и {@link #type} — {@code LAZY}-сущности. Логика маршрутизации обычно
 *       завязана на их {@code code}. См. Javadoc {@link RequestStatus} и {@link RequestType}.
 *   <li>{@link #client} и {@link #storageUnit} необязательны ({@code nullable} по умолчанию) —
 *       теоретически возможна заявка без клиента или юнита. Проверяйте на {@code null} в
 *       бизнес-логике, если это не intended.
 *   <li>{@link #equals} / {@link #hashCode} по {@code id} — транзиентные объекты с {@code id ==
 *       null} равны. Не используйте в коллекциях до персиста.
 * </ul>
 */
@Entity
@Table(name = "requests")
public class Request {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_id")
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "unit_id")
    private StorageUnit storageUnit;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "status_id")
    private RequestStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "type_id")
    private RequestType type;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    /**
     * Дополнительные параметры заявки (key-value). Управляется через {@link #addProperty(String,
     * String)}. {@code orphanRemoval = true} — удаление из коллекции удаляет запись из БД.
     */
    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RequestProperty> properties = new ArrayList<>();

    public Request() {}

    public Request(
            Long id,
            Client client,
            StorageUnit storageUnit,
            RequestStatus status,
            RequestType type,
            LocalDateTime createdAt,
            LocalDateTime processedAt) {
        this.id = id;
        this.client = client;
        this.storageUnit = storageUnit;
        this.status = status;
        this.type = type;
        this.createdAt = createdAt;
        this.processedAt = processedAt;
    }

    // === getters / setters ===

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

    public RequestStatus getStatus() {
        return status;
    }

    public void setStatus(RequestStatus status) {
        this.status = status;
    }

    public RequestType getType() {
        return type;
    }

    public void setType(RequestType type) {
        this.type = type;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(LocalDateTime processedAt) {
        this.processedAt = processedAt;
    }

    public List<RequestProperty> getProperties() {
        return properties;
    }

    public void setProperties(List<RequestProperty> properties) {
        this.properties = properties;
    }

    /**
     * Создаёт {@link RequestProperty} с заданными {@code name}/{@code value}, привязывает её к этой
     * заявке и добавляет в коллекцию. Используйте этот метод вместо ручного конструирования
     * свойства — он гарантирует корректную двунаправленную связь.
     */
    public void addProperty(String name, String value) {
        RequestProperty p = new RequestProperty();
        p.setRequest(this);
        p.setName(name);
        p.setValue(value);
        this.properties.add(p);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Request request = (Request) o;
        return Objects.equals(id, request.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
