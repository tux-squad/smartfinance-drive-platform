package com.smartfinance.smartfinancedriveplatform.analytics.domain.model.commands;

import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentCode;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ParticipantId;

/**
 * Command to assign (or retrieve sticky) variant for a participant in an experiment.
 */
public record AssignExperimentVariantCommand(
        ParticipantId participantId,
        ExperimentCode experimentCode
) {
}
