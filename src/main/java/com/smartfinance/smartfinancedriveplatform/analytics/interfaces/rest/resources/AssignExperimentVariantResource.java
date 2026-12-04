package com.smartfinance.smartfinancedriveplatform.analytics.interfaces.rest.resources;

import jakarta.validation.constraints.NotBlank;

/**
 * REST Request resource for requesting or retrieving a sticky experiment variant assignment (US-49).
 */
public record AssignExperimentVariantResource(
        @NotBlank(message = "Participant ID is required")
        String participantId,

        @NotBlank(message = "Experiment code is required")
        String experimentCode
) {
}
