package com.smartfinance.smartfinancedriveplatform.analytics.infrastructure.persistence.jpa.entities;

import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentVariant;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity mapping the 'experiment_assignments' table.
 */
@Entity
@Table(name = "experiment_assignments")
@Getter
@Setter
@NoArgsConstructor
public class ExperimentAssignmentJPAEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "participant_id", nullable = false, length = 100)
    private String participantId;

    @Column(name = "experiment_code", nullable = false, length = 20)
    private String experimentCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "variant", nullable = false, length = 30)
    private ExperimentVariant variant;

    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt;
}
