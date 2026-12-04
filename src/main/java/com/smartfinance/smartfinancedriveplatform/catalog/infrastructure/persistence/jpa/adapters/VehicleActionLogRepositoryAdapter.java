package com.smartfinance.smartfinancedriveplatform.catalog.infrastructure.persistence.jpa.adapters;

import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.aggregates.VehicleActionLog;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.repositories.VehicleActionLogRepository;
import com.smartfinance.smartfinancedriveplatform.catalog.infrastructure.persistence.jpa.entities.VehicleActionLogJPAEntity;
import com.smartfinance.smartfinancedriveplatform.catalog.infrastructure.persistence.jpa.repositories.SpringDataVehicleActionLogRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Persistence adapter implementing {@link VehicleActionLogRepository} via Spring Data JPA.
 */
@Component
public class VehicleActionLogRepositoryAdapter implements VehicleActionLogRepository {

    private final SpringDataVehicleActionLogRepository repository;

    public VehicleActionLogRepositoryAdapter(SpringDataVehicleActionLogRepository repository) {
        this.repository = repository;
    }

    @Override
    public VehicleActionLog save(VehicleActionLog actionLog) {
        VehicleActionLogJPAEntity entity = new VehicleActionLogJPAEntity();
        entity.setId(actionLog.getId());
        entity.setVehicleId(actionLog.getVehicleId());
        entity.setActionType(actionLog.getActionType());
        entity.setPreviousValue(actionLog.getPreviousValue());
        entity.setNewValue(actionLog.getNewValue());
        entity.setDaysOnLot(actionLog.getDaysOnLot());
        entity.setOccurredAt(actionLog.getOccurredAt());
        return toDomain(repository.save(entity));
    }

    @Override
    public List<VehicleActionLog> findByVehicleIdOrderByOccurredAtDesc(UUID vehicleId) {
        return repository.findByVehicleIdOrderByOccurredAtDesc(vehicleId).stream()
                .map(this::toDomain)
                .toList();
    }

    private VehicleActionLog toDomain(VehicleActionLogJPAEntity entity) {
        return new VehicleActionLog(
                entity.getId(),
                entity.getVehicleId(),
                entity.getActionType(),
                entity.getPreviousValue(),
                entity.getNewValue(),
                entity.getDaysOnLot(),
                entity.getOccurredAt()
        );
    }
}
