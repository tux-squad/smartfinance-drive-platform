package com.smartfinance.smartfinancedriveplatform.analytics.domain.model.queries;

import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentCode;

import java.time.Instant;

/**
 * Query to retrieve aggregated funnel metrics for an experiment within an optional time window.
 */
public record GetExperimentFunnelQuery(
        ExperimentCode experimentCode,
        Instant from,
        Instant to
) {
}
