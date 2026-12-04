package com.smartfinance.smartfinancedriveplatform.catalog.domain.repositories;

import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.aggregates.VehicleActionLog;

import java.util.List;
import java.util.UUID;

/**
 * Domain repository port for {@link VehicleActionLog} records.
 */
public interface VehicleActionLogRepository {

    VehicleActionLog save(VehicleActionLog actionLog);

    List<VehicleActionLog> findByVehicleIdOrderByOccurredAtDesc(UUID vehicleId);
}
