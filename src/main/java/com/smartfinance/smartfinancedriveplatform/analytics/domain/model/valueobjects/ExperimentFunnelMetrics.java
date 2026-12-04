package com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects;

import java.util.Map;

/**
 * Aggregated funnel metrics grouped by variant and event name.
 */
public record ExperimentFunnelMetrics(
        String experimentCode,
        long totalEvents,
        long uniqueParticipants,
        Map<String, Map<String, Long>> stepCountsByVariant
) {
}
