package com.smartfinance.smartfinancedriveplatform.iam.domain.model.commands;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Command to verify a pending user's personal identity (DNI via RENIEC) and activate the account.
 */
public record VerifyOnboardingIdentityCommand(
        String email,
        String dni,
        String fullLegalNames,
        LocalDate dateOfBirth,
        String phoneCountryCode,
        String mobilePhone,
        BigDecimal monthlyIncomeAmount,
        String monthlyIncomeCurrency,
        String employmentStatus
) {
}
