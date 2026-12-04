package com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects;

import java.time.Instant;
import java.util.UUID;

/**
 * Anonymized experiment event row safe for researcher export without PII.
 */
public record AnonymizedExperimentEventRow(
        UUID eventId,
        String experimentCode,
        String variant,
        String anonymizedParticipantHash,
        String eventName,
        String platform,
        String metadataJson,
        Instant occurredAt
) {
}
