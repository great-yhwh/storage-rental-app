package com.storage.rental.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.storage.rental.entity.Period;

@Repository
public interface PeriodRepository extends JpaRepository<Period, Long> {
    Optional<Period> findByMonth(String month);
}
