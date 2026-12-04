package com.smartfinance.smartfinancedriveplatform.partners.infrastructure.persistence.jpa.repositories;

import com.smartfinance.smartfinancedriveplatform.partners.infrastructure.persistence.jpa.entities.DemoRequestJPAEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/**
 * Spring Data JPA repository for {@link DemoRequestJPAEntity}.
 */
@Repository
public interface SpringDataDemoRequestRepository extends JpaRepository<DemoRequestJPAEntity, UUID> {
}
