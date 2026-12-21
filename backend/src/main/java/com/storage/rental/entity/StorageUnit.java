package com.storage.rental.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.persistence.*;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Единица хранения — кладовка (таблица {@code storage_units}).
 *
 * <p>Конкретный сдаваемый в аренду объект, расположенный по адресу ({@link Address}). Участвует в
 * заявках ({@link Request}), договорах ({@link Agreement}). К юниту привязаны медиафайлы ({@link
 * StorageUnitMedia}).
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>{@link #isPublished} — флаг «опубликован» для клиентской витрины. {@code null} трактуется
 *       как «не опубликован» (учитывайте в запросах репозитория: {@code WHERE isPublished = true}).
 *   <li>Медиа добавляйте/удаляйте <b>только через</b> {@link #addMedia} / {@link #removeMedia} —
 *       они поддерживают двунаправленную связь и корректный {@code orphanRemoval}.
 *   <li>Создание/редактирование — через {@code StorageService} / админку.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>Оба {@code @ManyToOne}/{@code @OneToMany} — {@code EAGER}.</b> При выборке списка юнитов
 *       Hibernate подтянет и адрес, и все медиа — это классический источник N+1 и тяжёлых ответов.
 *       Кандидат на {@code LAZY} + {@code @EntityGraph} / {@code join fetch}.
 *   <li>{@code @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})} — защита от
 *       сериализации прокси. Но {@link Address} и медиа при этом уйдут в JSON целиком — следите за
 *       циклами (адрес → медиа → адрес) при сериализации.
 *   <li>{@link #isPublished} — {@code Boolean} (обёртка), а не {@code boolean}: допускает {@code
 *       null}. В отличие от {@code AdminUser.active}, здесь нет дефолтного {@code false} на уровне
 *       поля — при создании через конструктор с {@code null} значение так и останется {@code null}.
 *   <li>{@link #number} не уникален на уровне БД. Уникальность «номер в пределах адреса» не
 *       гарантируется — если она нужна, это должно обеспечиваться в сервисе или составным
 *       уникальным индексом.
 *   <li>{@link #area} — {@code Integer} (кв. м, предположительно). Единицы измерения в сущности не
 *       зафиксированы.
 *   <li>{@link #equals} / {@link #hashCode} по {@code id} — транзиентные объекты с {@code id ==
 *       null} равны. Не используйте в коллекциях до персиста.
 * </ul>
 */
@Entity
@Table(name = "storage_units")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class StorageUnit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "address_id")
    private Address address;

    @Column(length = 10, nullable = false)
    private String number;

    @Column(nullable = false)
    private Integer area;

    /** Опубликован ли юнит на витрине. {@code null} трактуйте как «нет». */
    @Column(name = "is_published")
    private Boolean isPublished;

    /**
     * Медиафайлы юнита. Загружаются {@code EAGER}. Управлять коллекцией только через {@link
     * #addMedia} / {@link #removeMedia}.
     */
    @OneToMany(
            mappedBy = "storageUnit",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.EAGER)
    private List<StorageUnitMedia> media = new ArrayList<>();

    public StorageUnit() {}

    public StorageUnit(Long id, Address address, String number, Integer area, Boolean isPublished) {
        this.id = id;
        this.address = address;
        this.number = number;
        this.area = area;
        this.isPublished = isPublished;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Address getAddress() {
        return address;
    }

    public void setAddress(Address address) {
        this.address = address;
    }

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    public Integer getArea() {
        return area;
    }

    public void setArea(Integer area) {
        this.area = area;
    }

    public Boolean getIsPublished() {
        return isPublished;
    }

    public void setIsPublished(Boolean isPublished) {
        this.isPublished = isPublished;
    }

    public List<StorageUnitMedia> getMedia() {
        return media;
    }

    public void setMedia(List<StorageUnitMedia> media) {
        this.media = media;
    }

    /**
     * Добавляет медиафайл и выставляет обратную ссылку. Используйте вместо {@code
     * getMedia().add(...)}.
     */
    public void addMedia(StorageUnitMedia item) {
        this.media.add(item);
        item.setStorageUnit(this);
    }

    /**
     * Удаляет медиафайл и обнуляет обратную ссылку. При {@code orphanRemoval = true} запись будет
     * удалена из БД при сохранении.
     */
    public void removeMedia(StorageUnitMedia item) {
        this.media.remove(item);
        item.setStorageUnit(null);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        StorageUnit unit = (StorageUnit) o;
        return Objects.equals(id, unit.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
