package com.smartfinance.smartfinancedriveplatform.analytics.domain.model.commands;

import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.EventId;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.EventName;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentCode;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentVariant;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ParticipantId;

import java.time.Instant;
import java.util.Map;

/**
 * Command to idempotently ingest an experiment telemetry event.
 */
public record IngestExperimentEventCommand(
        EventId eventId,
        ExperimentCode experimentCode,
        ExperimentVariant variant,
        ParticipantId participantId,
        EventName eventName,
        String platform,
        Map<String, String> metadata,
        Instant occurredAt
) {
}
