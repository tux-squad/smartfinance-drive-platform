package com.smartfinance.smartfinancedriveplatform.analytics.interfaces.rest.resources;

import java.time.Instant;
import java.util.UUID;

/**
 * REST Response resource representing a sticky experiment variant assignment.
 */
public record ExperimentAssignmentResource(
        UUID id,
        String participantId,
        String experimentCode,
        String variant,
        Instant assignedAt
) {
}
