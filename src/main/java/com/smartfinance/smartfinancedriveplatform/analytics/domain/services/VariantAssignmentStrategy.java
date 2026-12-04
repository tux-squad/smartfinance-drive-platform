package com.smartfinance.smartfinancedriveplatform.analytics.domain.services;

import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentCode;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentVariant;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ParticipantId;

/**
 * Strategy interface for assigning a participant to an experiment variant.
 */
public interface VariantAssignmentStrategy {

    ExperimentVariant assignVariant(ParticipantId participantId, ExperimentCode experimentCode);
}
