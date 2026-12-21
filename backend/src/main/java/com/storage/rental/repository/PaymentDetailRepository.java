package com.storage.rental.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.storage.rental.entity.PaymentDetail;

/**
 * Репозиторий реквизитов оплаты ({@link PaymentDetail}). Используется в {@code FixtureLoader} для
 * загрузки фикстур.
 */
@Repository
public interface PaymentDetailRepository extends JpaRepository<PaymentDetail, Long> {}
