package com.storage.rental.entity;

import java.util.Objects;

import jakarta.persistence.*;

/**
 * Дополнительный параметр заявки (таблица {@code request_properties}).
 *
 * <p>Хранит произвольные пары «имя — значение», привязанные к заявке ({@link Request}).
 * Используется для гибких, не фиксированных в схеме атрибутов (например: «срок аренды» → «3
 * месяца», «нужна страховка» → «да»).
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>Создавайте через {@link Request#addProperty(String, String)} — он выставит обратную ссылку
 *       на заявку. Ручное конструирование допустимо, но не забудьте {@link #setRequest(Request)}.
 *   <li>Удаление — через удаление из коллекции {@code Request.properties} (там {@code orphanRemoval
 *       = true}) или через репозиторий.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li>{@link #name} и {@link #value} необязательны ({@code nullable} по умолчанию) — возможны
 *       «пустые» свойства. Валидацию на непустоту, если она нужна, делайте в сервисе.
 *   <li>{@link #name} не уникален в пределах заявки — дубли имён допустимы. Если по имени
 *       планируется поиск/маппинг в Map, это может привести к неоднозначности.
 *   <li>{@link #value} — {@code TEXT}, без ограничения длины. Храните здесь только небольшие
 *       значения; для больших данных используйте отдельные сущности/файлы.
 *   <li>{@link #equals} / {@link #hashCode} по {@code id} — транзиентные объекты с {@code id ==
 *       null} равны. Не используйте в коллекциях до персиста.
 * </ul>
 */
@Entity
@Table(name = "request_properties")
public class RequestProperty {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id")
    private Request request;

    @Column(length = 100)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String value;

    public RequestProperty() {}

    public RequestProperty(Long id, Request request, String name, String value) {
        this.id = id;
        this.request = request;
        this.name = name;
        this.value = value;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Request getRequest() {
        return request;
    }

    public void setRequest(Request request) {
        this.request = request;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RequestProperty that = (RequestProperty) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
