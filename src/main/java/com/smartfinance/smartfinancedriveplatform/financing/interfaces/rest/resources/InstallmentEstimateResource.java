package com.smartfinance.smartfinancedriveplatform.financing.interfaces.rest.resources;

import java.math.BigDecimal;

/**
 * REST Response resource for lightweight installment estimation (US-34).
 */
public record InstallmentEstimateResource(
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
