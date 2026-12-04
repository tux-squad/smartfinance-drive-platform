package com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects;

import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;

import java.util.Set;

/**
 * Immutable Value Object representing an allowlisted experiment telemetry event name.
 */
public record EventName(String value) {

    private static final Set<String> ALLOWED_EVENTS = Set.of(
            "page_viewed",
            "catalog_viewed",
            "vehicle_card_viewed",
            "installment_adjusted",
            "simulator_opened",
            "simulation_saved",
            "pre_evaluation_started",
            "pre_evaluation_completed",
            "credit_application_submitted",
            "depreciation_viewed",
            "depreciation_opened",
            "test_drive_slot_selected",
            "test_drive_scheduled",
            "b2b_plan_viewed",
            "b2b_demo_requested"
    );

    public EventName {
        if (value == null || value.isBlank()) {
            throw new DomainValidationException("analytics.error.eventName.required");
        }
        String normalized = value.trim().toLowerCase();
        if (!ALLOWED_EVENTS.contains(normalized)) {
            throw new DomainValidationException("analytics.error.eventName.notAllowed");
        }
        value = normalized;
    }
}
