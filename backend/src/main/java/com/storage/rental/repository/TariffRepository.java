package com.storage.rental.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.storage.rental.entity.Tariff;

@Repository
public interface TariffRepository extends JpaRepository<Tariff, Long> {

    /** Все тарифы с загруженным периодом (для списка в админке). */
    @Query("SELECT t FROM Tariff t LEFT JOIN FETCH t.period")
    List<Tariff> findAllWithPeriod();

    /**
     * Находит тариф для указанного месяца (первый по id, если тарифов несколько на один период).
     *
     * <p>Используется в {@code StorageService.createRentalRequest} для расчёта суммы: {@code
     * monthlyPrice × months}.
     *
     * <p><b>Осторожно:</b> если на один период несколько тарифов — берётся первый по порядку. При
     * появлении «премиум/стандарт» на один месяц — доработать (например, выбирать по имени или по
     * минимальной цене).
     *
     * @param month номер месяца строкой: {@code "01"}..{@code "12"}
     * @return тариф или {@code Optional.empty()}, если для месяца нет тарифа
     */
    Optional<Tariff> findFirstByPeriodMonth(String month);

    /**
     * Есть ли тарифы, ссылающиеся на данный период. Используется в {@code
     * AdminController.deletePeriod} — предотвратить удаление периода, который используется в
     * тарифах (иначе FK violation → 500).
     */
    boolean existsByPeriodId(Long periodId);
}
