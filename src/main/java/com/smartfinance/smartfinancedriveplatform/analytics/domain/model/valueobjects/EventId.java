package com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects;

import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;

import java.util.UUID;

/**
 * Immutable Value Object representing an idempotency key for experiment event ingestion.
 */
public record EventId(UUID value) {

    private static final UUID NIL_UUID = new UUID(0L, 0L);

    public EventId {
        if (value == null || NIL_UUID.equals(value)) {
            throw new DomainValidationException("analytics.error.eventId.invalid");
        }
    }

    public static EventId fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new DomainValidationException("analytics.error.eventId.required");
        }
        try {
            return new EventId(UUID.fromString(raw.trim()));
        } catch (IllegalArgumentException ex) {
            throw new DomainValidationException("analytics.error.eventId.invalid");
        }
    }

    public static EventId generate() {
        return new EventId(UUID.randomUUID());
    }
}
