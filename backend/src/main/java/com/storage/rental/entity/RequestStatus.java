package com.storage.rental.entity;

import java.util.Objects;

import jakarta.persistence.*;

/**
 * Справочник статусов заявки (таблица {@code request_status}).
 *
 * <p>Определяет жизненный цикл заявки: от подачи до завершения/отклонения. Значения хранятся в БД и
 * могут редактироваться через админку без перекомпиляции
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>Для связи с заявкой — через {@code Request.status}. Логика приложения завязана на {@link
 *       #code} как на строковый литерал (например, {@code "NEW"}, {@code "APPROVED"}), поэтому
 *       значения {@code code} менять нельзя — это сломает бизнес-логику.
 *   <li>Для поиска — через {@code RequestStatusRepository} (обычно по {@code code}).
 *   <li>Новые статусы добавляются только не в рантайме.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li>{@link #equals} / {@link #hashCode} работают по {@code id}, поэтому два транзиентных (ещё
 *       не сохранённых) объекта с {@code id == null} будут равны. Не используйте их в {@code
 *       Set}/{@code Map} до персиста.
 *   <li>Поля {@code code} и {@code name} допускают {@code null}, а {@code code} не уникален на
 *       уровне БД — дубли возможны при ручном наполнении. {@code findByCode(...)} в этом случае
 *       может упасть с {@code NonUniqueResultException}.
 * </ul>
 */
@Entity
@Table(name = "request_status")
public class RequestStatus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 20)
    private String code;

    @Column(length = 20)
    private String name;

    public RequestStatus() {}

    public RequestStatus(Long id, String code, String name) {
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
        RequestStatus that = (RequestStatus) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
