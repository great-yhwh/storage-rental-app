package com.storage.rental.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * Медиафайл адреса (таблица {@code address_media}).
 *
 * <p>Фотография/файл, привязанный к адресу ({@link Address}): фасад здания, входная группа, подъезд
 * и т.п. Хранит только <b>URL</b> файла — сам файл лежит в файловом хранилище (см. {@code
 * FileStorageService}).
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>Создавайте через {@link Address#addMedia(AddressMedia)} — он выставит обратную ссылку на
 *       адрес. Ручное конструирование допустимо, но тогда не забудьте {@link #setAddress(Address)}.
 *   <li>Удаление — через {@link Address#removeMedia(AddressMedia)} (там {@code orphanRemoval =
 *       true}) — запись будет удалена из БД при сохранении адреса. Сам файл в хранилище при этом
 *       <b>не удаляется</b> — очистку файла нужно делать отдельно.
 *   <li>{@link #fileUrl} — путь для браузера/API, например {@code /uploads/addresses/uuid.jpg}.
 *       Формируется в {@code FileStorageService} при загрузке.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li>{@link #address} помечен {@code @JsonIgnore} — это защита от бесконечной рекурсии при
 *       сериализации: {@code Address.media} → {@code AddressMedia.address} → {@code Address.media}
 *       → ... Без этого Spring/Jackson упал бы со {@code StackOverflowError}.
 *   <li>{@link #createdAt} выставляется автоматически в {@code @PrePersist} и не обновляется
 *       ({@code updatable = false}). Не задавайте вручную — значение будет перезаписано при первом
 *       сохранении.
 *   <li>{@link #fileUrl} обязателен ({@code nullable = false}), но <b>не уникален</b> —
 *       теоретически два медиа могут ссылаться на один и тот же файл. Если это нежелательно,
 *       проверяйте в сервисе.
 *   <li>Класс <b>не переопределяет</b> {@code equals}/{@code hashCode}. В отличие от большинства
 *       сущностей проекта — сравнение по идентичности объекта. Учтите, если будете складывать медиа
 *       в {@code Set}/{@code Map} или сравнивать после перезагрузки из БД.
 *   <li>Нет поля {@code sortOrder}/{@code position} — порядок медиа определяется порядком в
 *       коллекции {@code Address.media} и порядком вставки в БД. Если важен порядок показа (главное
 *       фото первым) — это нужно обеспечивать на уровне сервиса/сортировки.
 *   <li>Нет ссылки на тип/размер файла — валидация формата и лимитов целиком на {@code
 *       FileStorageService}.
 * </ul>
 */
@Entity
@Table(name = "address_media")
public class AddressMedia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * URL файла для браузера/API, например {@code /uploads/addresses/uuid.jpg}. Обязателен, не
     * уникален. Сам файл хранится вне БД.
     */
    @Column(name = "file_url", nullable = false)
    private String fileUrl;

    /**
     * Адрес-владелец. {@code LAZY}, обязателен. {@code @JsonIgnore} — защита от рекурсии при
     * сериализации в JSON.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "address_id", nullable = false)
    @JsonIgnore
    private Address address;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Выставляет {@link #createdAt} при первом сохранении. Не вызывайте вручную. */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public AddressMedia() {}

    public AddressMedia(String fileUrl, Address address) {
        this.fileUrl = fileUrl;
        this.address = address;
    }

    public Long getId() {
        return id;
    }

    public String getFileUrl() {
        return fileUrl;
    }

    public void setFileUrl(String fileUrl) {
        this.fileUrl = fileUrl;
    }

    public Address getAddress() {
        return address;
    }

    public void setAddress(Address address) {
        this.address = address;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
