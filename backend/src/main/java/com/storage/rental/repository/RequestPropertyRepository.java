package com.storage.rental.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.storage.rental.entity.RequestProperty;

/**
 * Репозиторий свойств заявки ({@link RequestProperty}). Используется в {@code FixtureLoader} для
 * загрузки фикстур.
 */
@Repository
public interface RequestPropertyRepository extends JpaRepository<RequestProperty, Long> {}
