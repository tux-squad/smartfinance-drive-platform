package com.smartfinance.smartfinancedriveplatform.analytics.domain.model.queries;

import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentCode;

import java.time.Instant;

/**
 * Query to export anonymized experiment events for external statistical analysis.
 */
public record ExportExperimentEventsQuery(
        ExperimentCode experimentCode,
        Instant from,
        Instant to
) {
}
