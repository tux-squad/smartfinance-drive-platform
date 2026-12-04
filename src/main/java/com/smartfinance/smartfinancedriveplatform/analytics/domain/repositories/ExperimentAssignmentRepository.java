package com.smartfinance.smartfinancedriveplatform.analytics.domain.repositories;

import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.aggregates.ExperimentAssignment;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentCode;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ParticipantId;

import java.util.List;
import java.util.Optional;

/**
 * Domain repository port for sticky {@link ExperimentAssignment} persistence.
 */
public interface ExperimentAssignmentRepository {

    Optional<ExperimentAssignment> findByParticipantIdAndExperimentCode(ParticipantId participantId, ExperimentCode experimentCode);

    List<ExperimentAssignment> findByParticipantId(ParticipantId participantId);

    ExperimentAssignment save(ExperimentAssignment assignment);
}
