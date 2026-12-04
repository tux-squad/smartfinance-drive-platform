package com.smartfinance.smartfinancedriveplatform.iam.interfaces.rest.resources;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * REST Request resource for completing onboarding identity verification via RENIEC DNI.
 */
public record VerifyOnboardingIdentityResource(
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        String email,

        @NotBlank(message = "DNI is required")
        @Pattern(regexp = "^\\d{8}$", message = "DNI must consist of exactly 8 numeric digits")
        String dni,

        @Size(max = 150, message = "Full legal names cannot exceed 150 characters")
        String fullLegalNames,

        @NotNull(message = "Date of birth is required")
        @Past(message = "Date of birth must be in the past")
        LocalDate dateOfBirth,

        @NotBlank(message = "Phone country code is required")
        @Size(max = 5, message = "Phone country code is invalid")
        String phoneCountryCode,

        @NotBlank(message = "Mobile phone is required")
        @Size(max = 15, message = "Mobile phone cannot exceed 15 digits")
        String mobilePhone,

        @NotNull(message = "Monthly income amount is required")
        @DecimalMin(value = "0.00", message = "Monthly income cannot be negative")
        BigDecimal monthlyIncomeAmount,

        @NotBlank(message = "Monthly income currency is required")
        @Size(min = 3, max = 3, message = "Monthly income currency must be a 3-letter code")
        String monthlyIncomeCurrency,

        @NotBlank(message = "Employment status is required")
        String employmentStatus
) {
}
