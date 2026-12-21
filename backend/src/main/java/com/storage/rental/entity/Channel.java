package com.storage.rental.entity;

import java.util.Objects;

import jakarta.persistence.*;

/**
 * Справочник каналов (таблица {@code channel}) — источник заявки или канал коммуникации (сайт,
 * телефон, мессенджер и т.п.). Семантика уточняется контекстом использования в {@code Request} /
 * сервисах.
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>Связь с заявкой — через {@code Request.channel} (уточнить по {@code Request}).
 *   <li>В отличие от {@link RequestStatus} и {@link RequestType}, здесь <b>нет поля {@code
 *       code}</b> — единственный бизнес-ключ это {@link #name}. Если логика завязана на канал, она
 *       сравнивает {@code name} (или {@code id}). Учитывайте это при переименованиях: смена {@code
 *       name} ломает логику.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li>{@link #equals} / {@link #hashCode} по {@code id} — транзиентные объекты с {@code id ==
 *       null} равны, не используйте в коллекциях до персиста.
 *   <li>{@code name} обязателен ({@code nullable = false}), но не уникален — дубли возможны.
 * </ul>
 */
@Entity
@Table(name = "channel")
public class Channel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 50, nullable = false)
    private String name;

    public Channel() {}

    public Channel(Long id, String name) {
        this.id = id;
        this.name = name;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Channel channel = (Channel) o;
        return Objects.equals(id, channel.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
