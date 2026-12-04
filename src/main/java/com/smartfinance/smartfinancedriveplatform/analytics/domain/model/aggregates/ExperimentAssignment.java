package com.smartfinance.smartfinancedriveplatform.analytics.domain.model.aggregates;

import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentCode;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentVariant;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ParticipantId;
import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain entity representing a sticky experiment variant assignment for a participant.
 */
@Getter
public class ExperimentAssignment {

    private final UUID id;
    private final ParticipantId participantId;
    private final ExperimentCode experimentCode;
    private final ExperimentVariant variant;
    private final Instant assignedAt;

    public ExperimentAssignment(
            UUID id,
            ParticipantId participantId,
            ExperimentCode experimentCode,
            ExperimentVariant variant,
            Instant assignedAt) {
        if (participantId == null || experimentCode == null || variant == null) {
            throw new DomainValidationException("analytics.error.experimentAssignment.incomplete");
        }
        this.id = id != null ? id : UUID.randomUUID();
        this.participantId = participantId;
        this.experimentCode = experimentCode;
        this.variant = variant;
        this.assignedAt = assignedAt != null ? assignedAt : Instant.now();
    }
}
