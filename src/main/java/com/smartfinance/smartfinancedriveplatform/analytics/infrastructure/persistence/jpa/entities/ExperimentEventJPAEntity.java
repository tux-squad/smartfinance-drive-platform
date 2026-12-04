package com.smartfinance.smartfinancedriveplatform.analytics.infrastructure.persistence.jpa.entities;

import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentVariant;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity mapping the 'experiment_events' table.
 */
@Entity
@Table(name = "experiment_events")
@Getter
@Setter
@NoArgsConstructor
public class ExperimentEventJPAEntity {

    @Id
    @Column(name = "event_id", nullable = false, updatable = false)
    private UUID eventId;

    @Column(name = "experiment_code", nullable = false, length = 20)
    private String experimentCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "variant", nullable = false, length = 30)
    private ExperimentVariant variant;

    @Column(name = "participant_id", nullable = false, length = 100)
    private String participantId;

    @Column(name = "event_name", nullable = false, length = 64)
    private String eventName;

    @Column(name = "platform", nullable = false, length = 20)
    private String platform;

    @Column(name = "metadata_json", nullable = false, columnDefinition = "TEXT")
    private String metadataJson;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;
}
