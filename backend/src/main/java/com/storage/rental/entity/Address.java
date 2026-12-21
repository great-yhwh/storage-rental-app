package com.storage.rental.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.persistence.*;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Адрес объекта хранения (таблица {@code addresses}).
 *
 * <p>Описывает географическое положение склада: город, улицу, корпус и строение. К адресу привязан
 * набор медиафайлов ({@link AddressMedia}) — фотографии фасада, подъезда, входной группы и т.п.
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>Привязан к {@code StorageUnit} (см. {@code StorageUnit.address}) — адрес один, юнитов может
 *       быть много.
 *   <li>Медиа добавляйте и удаляйте <b>только через</b> {@link #addMedia(AddressMedia)} / {@link
 *       #removeMedia(AddressMedia)} — они поддерживают двунаправленную связь и корректный {@code
 *       orphanRemoval}. Прямое манипулирование {@code getMedia().add(...)} оставит {@code
 *       AddressMedia.address == null} и приведёт к рассинхрону.
 *   <li>Коллекция {@code media} загружается {@code EAGER} — при выборке адреса медиа подтягиваются
 *       сразу. При массовых выборках это может быть накладно (см. «Осторожно»).
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li>{@code fetch = FetchType.EAGER} на {@code media} — при загрузке списка адресов Hibernate
 *       выполнит доп. запрос(ы) за медиа. Если адресов много, рассмотрите {@code LAZY} +
 *       {@code @EntityGraph} / {@code join fetch} в репозитории.
 *   <li>{@code @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})} — защита от
 *       сериализации прокси Hibernate в JSON. Нужна, т.к. адрес может прийти в контроллер как
 *       lazy-прокси. Обратная сторона: при сериализации {@code Address} в JSON поле {@code media}
 *       уйдёт в ответ целиком — если у {@link AddressMedia} нет обратной защиты от цикла, возможна
 *       рекурсия. Проверьте {@code @JsonIgnore} / {@code @JsonBackReference} в {@link
 *       AddressMedia}.
 *   <li>{@link #equals} / {@link #hashCode} по {@code id} — транзиентные объекты с {@code id ==
 *       null} равны. Не используйте в {@code Set}/{@code Map} до персиста.
 *   <li>Поля {@code block} и {@code stroenie} необязательны ({@code nullable} по умолчанию {@code
 *       true}) — при отображении адреса в UI учитывайте возможный {@code null}.
 * </ul>
 */
@Entity
@Table(name = "addresses")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Address {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 100, nullable = false)
    private String city;

    @Column(length = 100, nullable = false)
    private String street;

    @Column(length = 100)
    private String block;

    @Column(length = 100)
    private String stroenie;

    /**
     * Медиафайлы адреса. Загружаются {@code EAGER}. Управлять коллекцией только через {@link
     * #addMedia} / {@link #removeMedia}.
     */
    @OneToMany(
            mappedBy = "address",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.EAGER)
    private List<AddressMedia> media = new ArrayList<>();

    public Address() {}

    public Address(Long id, String city, String street, String block, String stroenie) {
        this.id = id;
        this.city = city;
        this.street = street;
        this.block = block;
        this.stroenie = stroenie;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getStreet() {
        return street;
    }

    public void setStreet(String street) {
        this.street = street;
    }

    public String getBlock() {
        return block;
    }

    public void setBlock(String block) {
        this.block = block;
    }

    public String getStroenie() {
        return stroenie;
    }

    public void setStroenie(String stroenie) {
        this.stroenie = stroenie;
    }

    public List<AddressMedia> getMedia() {
        return media;
    }

    public void setMedia(List<AddressMedia> media) {
        this.media = media;
    }

    /**
     * Добавляет медиафайл и выставляет обратную ссылку. Используйте этот метод вместо {@code
     * getMedia().add(...)}.
     */
    public void addMedia(AddressMedia item) {
        this.media.add(item);
        item.setAddress(this);
    }

    /**
     * Удаляет медиафайл и обнуляет обратную ссылку. При {@code orphanRemoval = true} запись будет
     * удалена из БД при сохранении.
     */
    public void removeMedia(AddressMedia item) {
        this.media.remove(item);
        item.setAddress(null);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Address address = (Address) o;
        return Objects.equals(id, address.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
