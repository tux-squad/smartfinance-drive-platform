package com.smartfinance.smartfinancedriveplatform.financing.domain.model.valueobjects;

import java.math.BigDecimal;

/**
 * Immutable Value Object representing a lightweight non-persisted installment estimate (US-34).
 */
public record InstallmentEstimate(
        String currency,
        BigDecimal vehiclePriceAmount,
        BigDecimal downPaymentPercentage,
        BigDecimal downPaymentAmount,
        BigDecimal financedAmount,
        int loanTermMonths,
        BigDecimal annualEffectiveRate,
        BigDecimal estimatedMonthlyInstallment
) {
}
