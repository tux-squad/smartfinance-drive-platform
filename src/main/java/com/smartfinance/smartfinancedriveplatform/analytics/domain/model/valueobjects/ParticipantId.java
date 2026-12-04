package com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects;

import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;

/**
 * Immutable Value Object representing an anonymous experiment participant identifier.
 */
public record ParticipantId(String value) {

    private static final String NIL_UUID = "00000000-0000-0000-0000-000000000000";

    public ParticipantId {
        if (value == null || value.isBlank()) {
            throw new DomainValidationException("analytics.error.participantId.required");
        }
        String normalized = value.trim();
        if (NIL_UUID.equals(normalized) || normalized.length() > 100) {
            throw new DomainValidationException("analytics.error.participantId.invalid");
        }
        value = normalized;
    }

    @Override
    public String toString() {
        return value.length() <= 6 ? "***" : value.substring(0, 3) + "***" + value.substring(value.length() - 3);
    }
}
