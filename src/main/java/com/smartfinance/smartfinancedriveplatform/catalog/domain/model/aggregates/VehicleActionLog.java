package com.smartfinance.smartfinancedriveplatform.catalog.domain.model.aggregates;

import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain entity recording dealership inventory actions such as price updates and SOLD transitions (US-31).
 */
@Getter
public class VehicleActionLog {

    private final UUID id;
    private final UUID vehicleId;
    private final String actionType;
    private final String previousValue;
    private final String newValue;
    private final Long daysOnLot;
    private final Instant occurredAt;

    public VehicleActionLog(
            UUID id,
            UUID vehicleId,
            String actionType,
            String previousValue,
            String newValue,
            Long daysOnLot,
            Instant occurredAt) {
        this.id = id != null ? id : UUID.randomUUID();
        this.vehicleId = vehicleId;
        this.actionType = actionType;
        this.previousValue = previousValue;
        this.newValue = newValue;
        this.daysOnLot = daysOnLot;
        this.occurredAt = occurredAt != null ? occurredAt : Instant.now();
    }
}
