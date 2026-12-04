package com.smartfinance.smartfinancedriveplatform.partners.interfaces.rest.resources;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * REST Request resource for submitting a B2B dealership demo request without charge or commitment (US-28).
 */
public record CreateDemoRequestResource(
        @NotBlank(message = "Contact name is required")
        @Size(max = 120, message = "Contact name cannot exceed 120 characters")
        String contactName,

        @NotBlank(message = "Dealership name is required")
        @Size(max = 150, message = "Dealership name cannot exceed 150 characters")
        String dealershipName,

        @NotBlank(message = "Dealership type is required")
        String dealershipType,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 150, message = "Email cannot exceed 150 characters")
        String email,

        @Size(max = 25, message = "Phone cannot exceed 25 characters")
        String phone,

        Long planId,

        @Size(max = 500, message = "Notes cannot exceed 500 characters")
        String notes
) {
}
