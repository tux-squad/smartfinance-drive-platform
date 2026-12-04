package com.smartfinance.smartfinancedriveplatform.catalog.infrastructure.persistence.jpa.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity mapping the 'vehicle_action_logs' table.
 */
@Entity
@Table(name = "vehicle_action_logs")
@Getter
@Setter
@NoArgsConstructor
public class VehicleActionLogJPAEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "vehicle_id", nullable = false)
    private UUID vehicleId;

    @Column(name = "action_type", nullable = false, length = 40)
    private String actionType;

    @Column(name = "previous_value", length = 120)
    private String previousValue;

    @Column(name = "new_value", length = 120)
    private String newValue;

    @Column(name = "days_on_lot")
    private Long daysOnLot;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;
}
