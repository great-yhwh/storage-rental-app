package com.storage.rental.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.storage.rental.entity.Request;

/**
 * Репозиторий заявок клиентов ({@link Request}).
 *
 * <p>Основные сценарии: список «мои заявки» для клиента, список всех заявок для админа, фильтрация
 * по статусу, подсчёт заявок в статусе (для дашборда/метрик).
 *
 * <p><b>Методы:</b>
 *
 * <ul>
 *   <li>{@link #findByClientIdOrderByCreatedAtDesc(Long)} — заявки конкретного клиента, новые
 *       сверху. Используется для {@code MyRequestDto} («мои заявки»).
 *   <li>{@link #findAllByOrderByCreatedAtDesc()} — все заявки, новые сверху. Админ-список заявок.
 *   <li>{@link #findAllByStatus_CodeOrderByCreatedAtDesc(String)} — заявки с данным кодом статуса,
 *       новые сверху. Фильтр в админке. {@code Status_Code} — обращение к полю {@code code}
 *       связанной сущности {@code RequestStatus}.
 *   <li>{@link #countByStatus_Code(String)} — количество заявок в статусе. Для дашборда/метрик
 *       (например, «сколько новых»).
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>{@code findByClientId...} не фильтрует по статусу.</b> Если клиенту нужно показывать
 *       только активные заявки — фильтруйте в сервисе или добавляйте метод.
 *   <li><b>Сортировка по {@code createdAt}.</b> Поле в {@link Request} <b>выставляется вручную</b>
 *       (нет {@code @PrePersist}), поэтому теоретически может быть {@code null}. Записи с {@code
 *       null} в {@code ORDER BY ... DESC} попадут в конец (поведение зависит от СУБД). Проверьте,
 *       что сервис всегда проставляет {@code createdAt} при создании.
 *   <li><b>Нет пагинации.</b> Все методы возвращают {@code List}. При росте числа заявок {@code
 *       findAllByOrderByCreatedAtDesc()} и {@code findByClientId...} будут тянуть всё в память.
 *       Кандидаты на {@code Pageable} / {@code Page<Request>}.
 *   <li><b>Нет фильтра по типу заявки.</b> Если понадобится — добавляйте {@code
 *       findAllByType_Code...} по аналогии со статусом.
 *   <li><b>Связи {@code client}, {@code storageUnit}, {@code status}, {@code type} — {@code
 *       LAZY}.</b> При маппинге в DTO вне транзакции сервиса получите {@code
 *       LazyInitializationException}. Либо маппьте внутри транзакции, либо используйте
 *       {@code @EntityGraph} / {@code join fetch} (потребует {@code @Query} — производные методы не
 *       поддерживают {@code @EntityGraph} на вложенных связях без явного запроса).
 * </ul>
 */
@Repository
public interface RequestRepository extends JpaRepository<Request, Long> {
    /**
     * Заявки клиента, новые сверху.
     *
     * @param clientId идентификатор клиента
     * @return список заявок (пустой, если заявок нет)
     */
    List<Request> findByClientIdOrderByCreatedAtDesc(Long clientId);

    /**
     * Все заявки, новые сверху. Админ-список.
     *
     * @return список всех заявок
     */
    List<Request> findAllByOrderByCreatedAtDesc();

    /**
     * Заявки с данным кодом статуса, новые сверху.
     *
     * @param statusCode код статуса (см. {@code RequestStatus.code})
     * @return список заявок в статусе
     */
    List<Request> findAllByStatus_CodeOrderByCreatedAtDesc(String statusCode);

    /**
     * Проверяет, есть ли у юнита заявка с одним из указанных кодов статуса — для проверки «юнит
     * занят» при подаче новой заявки.
     *
     * <p>Обычно используется с {@code ["APPROVED", "PAID", "ACTIVE"]} — статусы, при которых юнит
     * считается забронированным. Заявки в статусе {@code NEW} / {@code REJECTED} / {@code
     * CANCELLED} не считаются «занят» — несколько клиентов могут подать заявку на один свободный
     * юнит, админ выберет.
     *
     * @param unitId идентификатор юнита ({@code StorageUnit.id})
     * @param statusCodes коды статусов, при которых юнит считается занятым
     * @return {@code true}, если есть хотя бы одна такая заявка
     */
    boolean existsByStorageUnitIdAndStatus_CodeIn(Long unitId, Collection<String> statusCodes);

    /** Есть ли заявки данного клиента. */
    boolean existsByClientId(Long clientId);

    /**
     * Количество заявок в данном статусе. Для метрик/дашборда.
     *
     * @param statusCode код статуса
     * @return количество заявок
     */
    long countByStatus_Code(String statusCode);
}
