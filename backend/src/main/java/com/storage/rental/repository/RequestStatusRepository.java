package com.storage.rental.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.storage.rental.entity.RequestStatus;

/**
 * Репозиторий справочника статусов заявки ({@link RequestStatus}).
 *
 * <p>Используется для получения статуса по коду при создании/смене статуса заявки (см. {@code
 * StorageService}, {@code ClientService}).
 *
 * <p><b>Методы:</b>
 *
 * <ul>
 *   <li>{@link #findByCode(String)} — статус по коду (например, {@code "NEW"}, {@code "APPROVED"}).
 *       Возвращает {@code Optional}.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>{@code code} не уникален на уровне БД</b> (в {@link RequestStatus} нет {@code unique =
 *       true}). Если в справочнике окажутся два статуса с одинаковым {@code code}, {@code
 *       findByCode} упадёт с {@code NonUniqueResultException}. Это реальный риск при ручном
 *       наполнении БД. Рекомендуется добавить уникальный индекс на {@code code} миграцией.
 *   <li><b>{@code code} может быть {@code null}</b> (в сущности нет {@code nullable = false}).
 *       {@code findByCode(null)} вернёт {@code Optional.empty()} (SQL {@code = NULL} не матчит) —
 *       но не полагайтесь на это, проверяйте на {@code null} в сервисе.
 *   <li>Методов поиска по имени нет — если понадобится (например, для админки), добавляйте {@code
 *       findByName}.
 *   <li>Справочник небольшой — при частых вызовах имеет смысл кэшировать (например,
 *       {@code @Cacheable} или загрузка в память при старте), чтобы не ходить в БД на каждую
 *       заявку.
 * </ul>
 */
@Repository
public interface RequestStatusRepository extends JpaRepository<RequestStatus, Long> {
    /**
     * Находит статус по коду.
     *
     * @param code код статуса (например, {@code "NEW"})
     * @return статус или {@code Optional.empty()}
     * @throws org.springframework.dao.IncorrectResultSizeDataAccessException если в БД есть дубли с
     *     одинаковым {@code code}
     */
    Optional<RequestStatus> findByCode(String code);
}
