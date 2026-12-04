package com.smartfinance.smartfinancedriveplatform.analytics.interfaces.rest.resources;

import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.Map;

/**
 * REST Request resource for idempotent experiment event ingestion (US-46).
 */
public record IngestExperimentEventResource(
        @NotBlank(message = "Event ID is required")
        String eventId,

        @NotBlank(message = "Experiment code is required")
        String experimentCode,

        @NotBlank(message = "Variant is required")
        String variant,

        @NotBlank(message = "Participant ID is required")
        String participantId,

        @NotBlank(message = "Event name is required")
        String eventName,

        String platform,
        Map<String, String> metadata,
        Instant occurredAt
) {
}
