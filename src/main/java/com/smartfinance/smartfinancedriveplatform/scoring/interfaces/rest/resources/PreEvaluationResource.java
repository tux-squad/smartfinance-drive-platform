package com.smartfinance.smartfinancedriveplatform.scoring.interfaces.rest.resources;

import java.math.BigDecimal;

/**
 * REST Response resource for pre-evaluation borrowing capacity and recommended installment (US-23, US-24, US-44).
 */
public record PreEvaluationResource(
        boolean preloadedFromProfile,
        String nationalId,
        String currency,
        BigDecimal monthlyIncome,
        BigDecimal monthlyDebts,
        BigDecimal recommendedInstallment,
        BigDecimal maxBorrowingCapacity,
        BigDecimal dtiRatio,
        int numericScore,
        String riskTier,
        boolean overIndebted
) {
}
