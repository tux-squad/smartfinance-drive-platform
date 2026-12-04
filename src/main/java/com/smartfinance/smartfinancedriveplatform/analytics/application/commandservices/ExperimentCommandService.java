package com.smartfinance.smartfinancedriveplatform.analytics.application.commandservices;

import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.aggregates.ExperimentAssignment;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.commands.AssignExperimentVariantCommand;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.commands.IngestExperimentEventCommand;

/**
 * Application command service for experiment event ingestion and variant assignment.
 */
public interface ExperimentCommandService {

    /**
     * Ingests an experiment event idempotently. Returns true if newly stored or already processed.
     */
    boolean handle(IngestExperimentEventCommand command);

    /**
     * Returns the participant's sticky variant assignment, creating one if not yet assigned.
     */
    ExperimentAssignment handle(AssignExperimentVariantCommand command);
}
