package com.smartfinance.smartfinancedriveplatform.partners.interfaces.rest.resources;

import java.time.Instant;
import java.util.UUID;

/**
 * REST Response resource confirming a B2B dealership demo request without charge or commitment.
 */
public record DemoRequestResource(
        UUID id,
        String contactName,
        String dealershipName,
        String dealershipType,
        String email,
        String status,
        boolean noCommitment,
        String message,
        Instant createdAt
) {
}
