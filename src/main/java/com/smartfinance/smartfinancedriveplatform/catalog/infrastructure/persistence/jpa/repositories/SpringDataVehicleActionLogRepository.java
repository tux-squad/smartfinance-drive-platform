package com.smartfinance.smartfinancedriveplatform.catalog.infrastructure.persistence.jpa.repositories;

import com.smartfinance.smartfinancedriveplatform.catalog.infrastructure.persistence.jpa.entities.VehicleActionLogJPAEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link VehicleActionLogJPAEntity}.
 */
@Repository
public interface SpringDataVehicleActionLogRepository extends JpaRepository<VehicleActionLogJPAEntity, UUID> {
    List<VehicleActionLogJPAEntity> findByVehicleIdOrderByOccurredAtDesc(UUID vehicleId);
}
