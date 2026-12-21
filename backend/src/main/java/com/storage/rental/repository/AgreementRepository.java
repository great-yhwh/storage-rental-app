package com.storage.rental.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.storage.rental.entity.Agreement;

@Repository
public interface AgreementRepository extends JpaRepository<Agreement, Long> {
    @Query(
            "SELECT a FROM Agreement a LEFT JOIN FETCH a.client LEFT JOIN FETCH a.storageUnit ORDER BY a.id DESC")
    List<Agreement> findAllWithClientAndUnit();

    /** Есть ли договоры данного клиента. */
    boolean existsByClientId(Long clientId);

    /** Есть ли договоры на данный юнит. */
    boolean existsByStorageUnitId(Long unitId);
}
