package com.smartfinance.smartfinancedriveplatform.partners.infrastructure.persistence.jpa.repositories;

import com.smartfinance.smartfinancedriveplatform.partners.infrastructure.persistence.jpa.entities.DealershipPersistenceEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for DealershipPersistenceEntity.
 */
public interface SpringDataDealershipRepository extends JpaRepository<DealershipPersistenceEntity, UUID> {

    Optional<DealershipPersistenceEntity> findByUserId(String userId);

    Optional<DealershipPersistenceEntity> findByRuc(String ruc);

    Optional<DealershipPersistenceEntity> findByName(String name);

    boolean existsByRuc(String ruc);

    boolean existsByName(String name);

    Page<DealershipPersistenceEntity> findByActiveTrue(Pageable pageable);

    @Query("SELECT d FROM DealershipPersistenceEntity d WHERE d.active = true AND " +
           "(LOWER(d.name) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(d.ruc) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<DealershipPersistenceEntity> findAllActiveWithSearch(@Param("search") String search, Pageable pageable);

    int countByActive(boolean active);
}
