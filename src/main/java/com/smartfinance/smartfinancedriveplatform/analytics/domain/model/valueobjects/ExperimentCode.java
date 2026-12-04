package com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects;

import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;

import java.util.Set;

/**
 * Immutable Value Object representing an allowlisted experiment code (EX01..EX12).
 */
public record ExperimentCode(String value) {

    private static final Set<String> ALLOWED_CODES = Set.of(
            "EX01", "EX02", "EX03", "EX04", "EX05", "EX06",
            "EX07", "EX08", "EX10", "EX11", "EX12"
    );

    public ExperimentCode {
        if (value == null || value.isBlank()) {
            throw new DomainValidationException("analytics.error.experimentCode.required");
        }
        String normalized = value.trim().toUpperCase();
        if (!ALLOWED_CODES.contains(normalized)) {
            throw new DomainValidationException("analytics.error.experimentCode.invalid");
        }
        value = normalized;
    }
}
