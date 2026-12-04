package com.smartfinance.smartfinancedriveplatform.analytics.domain.model.aggregates;

import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.EventId;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.EventName;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentCode;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentVariant;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ParticipantId;
import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;
import lombok.Getter;

import java.time.Instant;
import java.util.Set;

/**
 * Domain entity representing an idempotent, anonymized experiment telemetry event.
 */
@Getter
public class ExperimentEvent {

    private static final Set<String> ALLOWED_PLATFORMS = Set.of("WEB", "MOBILE", "API");

    private final EventId eventId;
    private final ExperimentCode experimentCode;
    private final ExperimentVariant variant;
    private final ParticipantId participantId;
    private final EventName eventName;
    private final String platform;
    private final String metadataJson;
    private final Instant occurredAt;

    public ExperimentEvent(
            EventId eventId,
            ExperimentCode experimentCode,
            ExperimentVariant variant,
            ParticipantId participantId,
            EventName eventName,
            String platform,
            String metadataJson,
            Instant occurredAt) {
        if (eventId == null || experimentCode == null || variant == null || participantId == null || eventName == null) {
            throw new DomainValidationException("analytics.error.experimentEvent.incomplete");
        }
        String normalizedPlatform = platform != null ? platform.trim().toUpperCase() : "WEB";
        if (!ALLOWED_PLATFORMS.contains(normalizedPlatform)) {
            throw new DomainValidationException("analytics.error.platform.invalid");
        }
        this.eventId = eventId;
        this.experimentCode = experimentCode;
        this.variant = variant;
        this.participantId = participantId;
        this.eventName = eventName;
        this.platform = normalizedPlatform;
        this.metadataJson = (metadataJson != null && !metadataJson.isBlank()) ? metadataJson.trim() : "{}";
        this.occurredAt = occurredAt != null ? occurredAt : Instant.now();
    }
}
