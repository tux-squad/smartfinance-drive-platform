package com.smartfinance.smartfinancedriveplatform.iam.domain.model.commands;

import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.OnboardingAccountType;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Command representing an atomic (all-or-nothing) onboarding registration for Buyer, Dealership,
 * or Financial Institution accounts after email verification.
 */
public record CompleteOnboardingRegistrationCommand(
        OnboardingAccountType accountType,
        String email,
        String password,
        boolean termsAccepted,
        String verificationToken,
        // Buyer fields
        String dni,
        String fullLegalNames,
        LocalDate dateOfBirth,
        String phoneCountryCode,
        String mobilePhone,
        BigDecimal monthlyIncomeAmount,
        String monthlyIncomeCurrency,
        String employmentStatus,
        // Corporate (Dealership / Financial Institution) fields
        String ruc,
        String corporateEmail,
        String corporateVerificationToken
) {
}
