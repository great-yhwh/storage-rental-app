package com.storage.rental.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.storage.rental.entity.StorageUnit;

/**
 * Репозиторий единиц хранения — боксов/складов ({@link StorageUnit}).
 *
 * <p>Основной сценарий: выборка опубликованных юнитов для витрины клиента.
 *
 * <p><b>Методы:</b>
 *
 * <ul>
 *   <li>{@link #findAllByIsPublishedTrue()} — только опубликованные юниты ({@code isPublished =
 *       true}). Для клиентской витрины. Юниты с {@code isPublished = null} или {@code false} не
 *       попадают в выборку.
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>Тройной {@code EAGER}.</b> {@link StorageUnit} тянет {@code address} ({@code EAGER}) и
 *       {@code media} ({@code EAGER}), а {@code Address} тянет свои {@code media} ({@code EAGER}).
 *       {@code findAllByIsPublishedTrue()} на большом каталоге превратится в тяжёлый запрос с
 *       множеством join/подзапросов и дублированием строк. Кандидат №1 на рефакторинг: {@code LAZY}
 *       + {@code @EntityGraph} / {@code join fetch}.
 *   <li><b>Нет фильтров по адресу/площади/цене.</b> Поиск юнитов «в городе X», «площадь от-до»,
 *       «цена до» — через {@code findAll} + фильтрацию в сервисе, что неэффективно. При развитии
 *       витрины понадобятся {@code @Query} с параметрами (и, вероятно, пагинация).
 *   <li><b>Нет пагинации.</b> {@code findAllByIsPublishedTrue()} возвращает {@code List} — все
 *       опубликованные юниты в память. При росте каталога — {@code Pageable}.
 *   <li><b>Проверка «свободен ли юнит».</b> В репозитории нет метода для проверки, занят ли юнит
 *       активным договором/заявкой. Если это нужно при подаче заявки ({@code RentalRequestDto}) —
 *       логика в сервисе через {@code RequestRepository} / {@code Agreement} (репозитория для
 *       {@code Agreement} в проекте нет — см. замечания ниже).
 * </ul>
 */
@Repository
public interface StorageUnitRepository extends JpaRepository<StorageUnit, Long> {
    /**
     * Все опубликованные юниты ({@code isPublished = true}). Для клиентской витрины.
     *
     * @return список опубликованных юнитов (пустой, если таких нет)
     */
    List<StorageUnit> findAllByIsPublishedTrue();
}
