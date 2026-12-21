package com.storage.rental.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.storage.rental.entity.RequestType;

/**
 * Репозиторий справочника типов заявки ({@link RequestType}).
 *
 * <p>Используется для получения типа заявки по коду при создании заявки (например, «аренда»,
 * «продление», «расторжение»).
 *
 * <p><b>Методы:</b>
 *
 * <ul>
 *   <li>{@link #findByCode(String)} — тип по коду. Возвращает {@code Optional}.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>{@code code} не уникален на уровне БД</b> (в {@link RequestType} нет {@code unique =
 *       true}). Дубли в справочнике → {@code NonUniqueResultException} в {@code findByCode}.
 *       Рекомендуется добавить уникальный индекс на {@code code} миграцией.
 *   <li>{@code code} может быть {@code null} — проверяйте на {@code null} в сервисе.
 *   <li>Как и {@link RequestStatusRepository}, справочник небольшой — кандидат на кэширование.
 * </ul>
 */
@Repository
public interface RequestTypeRepository extends JpaRepository<RequestType, Long> {
    /**
     * Находит тип заявки по коду.
     *
     * @param code код типа (например, {@code "RENTAL"})
     * @return тип или {@code Optional.empty()}
     * @throws org.springframework.dao.IncorrectResultSizeDataAccessException если в БД есть дубли с
     *     одинаковым {@code code}
     */
    Optional<RequestType> findByCode(String code);
}
