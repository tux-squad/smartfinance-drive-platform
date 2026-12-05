package com.smartfinance.smartfinancedriveplatform.iam.interfaces.rest.resources;

import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.OnboardingAccountType;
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
 * REST Request resource for atomic (all-or-nothing) onboarding registration.
 */
public record CompleteOnboardingRegistrationResource(
        @NotNull(message = "Account type is required (BUYER, DEALERSHIP, or FINANCIAL_INSTITUTION)")
        OnboardingAccountType accountType,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 100)
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
        String password,

        Boolean termsAccepted,

        @NotBlank(message = "Email verificationToken is required")
        String verificationToken,

        // Buyer fields (required when accountType == BUYER)
        @Pattern(regexp = "^\\d{8}$", message = "DNI must consist of exactly 8 numeric digits")
        String dni,

        @Size(max = 150)
        String fullLegalNames,

        @Past(message = "Date of birth must be in the past")
        LocalDate dateOfBirth,

        @Size(max = 5)
        String phoneCountryCode,

        @Size(max = 15)
        String mobilePhone,

        @DecimalMin(value = "0.00", message = "Monthly income must be non-negative")
        BigDecimal monthlyIncomeAmount,

        @Size(min = 3, max = 3, message = "Currency must be a 3-letter ISO code")
        String monthlyIncomeCurrency,

        String employmentStatus,

        // Corporate fields (required when accountType == DEALERSHIP or FINANCIAL_INSTITUTION)
        @Pattern(regexp = "^\\d{11}$", message = "RUC must consist of exactly 11 numeric digits")
        String ruc,

        @Email(message = "Corporate email must be valid")
        @Size(max = 100)
        String corporateEmail,

        String corporateVerificationToken
) {
}
