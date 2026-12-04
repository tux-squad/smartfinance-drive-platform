package com.smartfinance.smartfinancedriveplatform.partners.domain.model.aggregates;

import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;
import lombok.Getter;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * Domain entity representing a B2B dealership commercial demo request without commitment or charge (US-28).
 */
@Getter
public class DemoRequest {

    private static final Set<String> ALLOWED_TYPES = Set.of("NEW_CARS", "USED_CARS", "MULTIBRAND", "OFFICIAL_DEALER");

    private final UUID id;
    private final String contactName;
    private final String dealershipName;
    private final String dealershipType;
    private final String email;
    private final String phone;
    private final Long planId;
    private final String notes;
    private final String status;
    private final Instant createdAt;

    public DemoRequest(
            UUID id,
            String contactName,
            String dealershipName,
            String dealershipType,
            String email,
            String phone,
            Long planId,
            String notes,
            String status,
            Instant createdAt) {
        if (contactName == null || contactName.isBlank()) {
            throw new DomainValidationException("partners.error.demoRequest.contactName.required");
        }
        if (dealershipName == null || dealershipName.isBlank()) {
            throw new DomainValidationException("partners.error.demoRequest.dealershipName.required");
        }
        if (email == null || email.isBlank()) {
            throw new DomainValidationException("partners.error.demoRequest.email.required");
        }
        String normalizedType = (dealershipType != null && !dealershipType.isBlank())
                ? dealershipType.trim().toUpperCase()
                : "MULTIBRAND";
        if (!ALLOWED_TYPES.contains(normalizedType)) {
            throw new DomainValidationException("partners.error.demoRequest.dealershipType.invalid");
        }
        this.id = id != null ? id : UUID.randomUUID();
        this.contactName = contactName.trim();
        this.dealershipName = dealershipName.trim();
        this.dealershipType = normalizedType;
        this.email = email.trim().toLowerCase();
        this.phone = phone != null ? phone.trim() : null;
        this.planId = planId;
        this.notes = notes != null ? notes.trim() : null;
        this.status = (status != null && !status.isBlank()) ? status.trim().toUpperCase() : "PENDING";
        this.createdAt = createdAt != null ? createdAt : Instant.now();
    }
}
