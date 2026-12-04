package com.smartfinance.smartfinancedriveplatform.financing.interfaces.rest.resources;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * REST Response resource representing a single bank offer in a multi-bank comparison table (US-26).
 */
public record MultiBankOfferResource(
        UUID financialEntityId,
        String financialEntityName,
        BigDecimal annualEffectiveRate,
        BigDecimal estimatedMonthlyInstallment,
        BigDecimal financedAmount,
        String currency,
        int loanTermMonths,
        String sourceLabel
) {
}
