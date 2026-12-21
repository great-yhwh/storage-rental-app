package com.storage.rental.entity;

import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.*;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * Клиент сервиса хранения (таблица {@code clients}).
 *
 * <p>Физическое лицо, арендующее бокс/склад. Участвует в заявках ({@code Request}), договорах
 * ({@code Agreement}) и платежах ({@code Payment}).
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>Идентификация — по {@link #phone} (уникален, обязателен). {@link #email} тоже уникален, но
 *       необязателен — на него опирайтесь осторожно: в БД может быть несколько клиентов с {@code
 *       email == null} (уникальность в SQL не распространяется на NULL).
 *   <li>{@link #registeredAt} <b>не выставляется автоматически</b> — задавайте его в сервисе при
 *       регистрации (в отличие от {@code AdminUser.createdAt}, у которого есть
 *       {@code @PrePersist}).
 *   <li>Создание/обновление — через {@code ClientService} и DTO ({@code ClientCreateDto}, {@code
 *       ClientUpdateDto}), не напрямую.
 *   <li>{@link #channelId} — <b>строковый идентификатор</b> канала (см. {@link Channel}). Это не
 *       JPA-связь и не FK: значение хранится как строка. См. «Осторожно».
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>Несогласованность с {@link Channel}.</b> В {@code Channel} ключ — {@code Long id}, а
 *       здесь {@code channelId} — {@code String} длиной 20. Это выглядит как «мягкая» связь без FK:
 *       целостность не гарантируется БД, возможны «висячие» значения. Уточните у автора кода/в
 *       миграциях, что здесь имеется в виду (id канала как строка? код?).
 *   <li>{@link #password} необязателен и, вероятно, пока не используется (у клиентов вход может
 *       быть по телефону/OTP). Если пароль всё же хранится — это тоже должен быть <b>хеш</b>, не
 *       открытый пароль.
 *   <li>{@link #email} с {@code unique = true} и без {@code nullable = false}: в большинстве СУБД
 *       допускается несколько {@code NULL}, но поведение зависит от движка — проверьте на своей БД.
 *   <li>{@link #equals} / {@link #hashCode} по {@code id} — транзиентные объекты с {@code id ==
 *       null} равны. Не используйте в коллекциях до персиста.
 * </ul>
 */
@Entity
@Table(name = "clients")
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Идентификатор канала привлечения (см. {@link Channel}) в виде строки. Не JPA-связь —
     * целостность на уровне БД не гарантируется.
     */
    @Column(name = "channel_id", length = 20)
    private String channelId;

    @Column(name = "first_name", length = 50)
    private String firstName;

    @Column(name = "last_name", length = 50)
    private String lastName;

    @Column(name = "middle_name", length = 50)
    private String middleName;

    @Column(length = 20, unique = true, nullable = false)
    private String phone;

    @Column(length = 255, unique = true)
    private String email;

    @Column(length = 255)
    private String password;

    @Column(name = "registered_at")
    private LocalDateTime registeredAt;

    public Client() {}

    public Client(
            Long id,
            String channelId,
            String firstName,
            String lastName,
            String middleName,
            String phone,
            String email,
            String password,
            LocalDateTime registeredAt) {
        this.id = id;
        this.channelId = channelId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.middleName = middleName;
        this.phone = phone;
        this.email = email;
        this.password = password;
        this.registeredAt = registeredAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getChannelId() {
        return channelId;
    }

    public void setChannelId(String channelId) {
        this.channelId = channelId;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getMiddleName() {
        return middleName;
    }

    public void setMiddleName(String middleName) {
        this.middleName = middleName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    /**
     * BCrypt-хеш пароля клиента.
     *
     * <p><b>{@code @JsonIgnore}</b> — защита от утечки в JSON: Redis-кэш ({@code
     * ClientService.getById}), логирование, API-ответы. JPA игнорирует Jackson-аннотации и работает
     * с полем напрямую — в БД хеш сохраняется как обычно.
     *
     * <p>При десериализации из кэша {@code password} будет {@code null} — это ожидаемо: для
     * аутентификации используется {@code ClientRepository.findByPhone(...)}, а не кэш.
     */
    @JsonIgnore
    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public LocalDateTime getRegisteredAt() {
        return registeredAt;
    }

    public void setRegisteredAt(LocalDateTime registeredAt) {
        this.registeredAt = registeredAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Client client = (Client) o;
        return Objects.equals(id, client.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
