package com.storage.rental.entity;

import java.util.Objects;

import jakarta.persistence.*;

/**
 * Справочник типов заявки (таблица {@code request_type}).
 *
 * <p>Определяет категорию обращения/операции (например: аренда, продление, расторжение, изменение
 * условий — конкретный набор приходит из БД). Как и {@link RequestStatus}, это справочник в БД
 * чтобы можно было расширять набор типов без перекомпиляции.
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>Для связи с заявкой — через {@code Request.type}.
 *   <li>Обработка заявки в сервисах маршрутизируется по {@link #code} (типичный паттерн: {@code if
 *       ("RENTAL".equals(type.getCode()))}). Значения {@code code} — часть контракта с
 *       бизнес-логикой, менять их нельзя.
 *   <li>Поиск — через {@code RequestTypeRepository}.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li>{@link #equals} / {@link #hashCode} работают по {@code id} — транзиентные объекты с {@code
 *       id == null} равны, не используйте в коллекциях до персиста.
 *   <li>{@code code} не уникален на уровне БД, {@code code}/{@code name} nullable — при ручном
 *       наполнении возможны дубли и {@code NonUniqueResultException}.
 * </ul>
 */
@Entity
@Table(name = "request_type")
public class RequestType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 50)
    private String code;

    @Column(length = 50)
    private String name;

    public RequestType() {}

    public RequestType(Long id, String code, String name) {
        this.id = id;
        this.code = code;
        this.name = name;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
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
        RequestType that = (RequestType) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
