package com.storage.rental.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * Медиафайл юнита хранения (таблица {@code storage_unit_media}).
 *
 * <p>Фотография/файл, привязанный к юниту ({@link StorageUnit}): интерьер бокса, ворота, стеллажи и
 * т.п. Хранит только <b>URL</b> файла — сам файл лежит в файловом хранилище (см. {@code
 * FileStorageService}).
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>Создавайте через {@link StorageUnit#addMedia(StorageUnitMedia)} — он выставит обратную
 *       ссылку на юнит. Ручное конструирование допустимо, но тогда не забудьте {@link
 *       #setStorageUnit(StorageUnit)}.
 *   <li>Удаление — через {@link StorageUnit#removeMedia(StorageUnitMedia)} (там {@code
 *       orphanRemoval = true}) — запись будет удалена из БД при сохранении юнита. Сам файл в
 *       хранилище при этом <b>не удаляется</b> — очистку файла нужно делать отдельно.
 *   <li>{@link #fileUrl} — путь для браузера/API, например {@code /uploads/units/uuid.jpg}.
 *       Формируется в {@code FileStorageService} при загрузке.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li>{@link #storageUnit} помечен {@code @JsonIgnore} — защита от бесконечной рекурсии при
 *       сериализации: {@code StorageUnit.media} → {@code StorageUnitMedia.storageUnit} → {@code
 *       StorageUnit.media} → ... Без этого ответ мобильному клиенту упал бы со {@code
 *       StackOverflowError}.
 *   <li>{@link #createdAt} выставляется автоматически в {@code @PrePersist} и не обновляется
 *       ({@code updatable = false}). Не задавайте вручную.
 *   <li>{@link #fileUrl} обязателен, но <b>не уникален</b> — дубли возможны. При необходимости
 *       проверяйте в сервисе.
 *   <li>Класс <b>не переопределяет</b> {@code equals}/{@code hashCode} — сравнение по идентичности
 *       объекта. Учтите при работе с {@code Set}/{@code Map} и после перезагрузки из БД.
 *   <li>Нет поля {@code sortOrder}/{@code position} — порядок медиа определяется порядком в
 *       коллекции и порядком вставки в БД. Если важен порядок показа (главное фото первым) —
 *       обеспечивайте на уровне сервиса/сортировки.
 *   <li>Нет ссылки на тип/размер файла — валидация формата и лимитов целиком на {@code
 *       FileStorageService}.
 * </ul>
 */
@Entity
@Table(name = "storage_unit_media")
public class StorageUnitMedia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * URL файла для браузера/API, например {@code /uploads/units/uuid.jpg}. Обязателен, не
     * уникален. Сам файл хранится вне БД.
     */
    @Column(name = "file_url", nullable = false)
    private String fileUrl;

    /**
     * Юнит-владелец. {@code LAZY}, обязателен. {@code @JsonIgnore} — защита от бесконечной рекурсии
     * при выдаче в JSON мобильному клиенту.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "storage_unit_id", nullable = false)
    @JsonIgnore // Защита от бесконечной рекурсии при выдаче в JSON мобильному клиенту
    private StorageUnit storageUnit;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public StorageUnitMedia() {}

    public StorageUnitMedia(String fileUrl, StorageUnit storageUnit) {
        this.fileUrl = fileUrl;
        this.storageUnit = storageUnit;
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

    public StorageUnit getStorageUnit() {
        return storageUnit;
    }

    public void setStorageUnit(StorageUnit storageUnit) {
        this.storageUnit = storageUnit;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
