package com.smartfinance.smartfinancedriveplatform.scoring.domain.model.valueobjects;

import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;

import java.math.BigDecimal;

/**
 * Immutable Value Object representing pre-evaluation borrowing capacity and recommended installment (US-23, US-24).
 */
public record BorrowingCapacity(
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
    public BorrowingCapacity {
        if (currency == null || currency.isBlank() || currency.trim().length() != 3) {
            throw new DomainValidationException("scoring.error.currency.invalid");
        }
        if (monthlyIncome == null || monthlyIncome.compareTo(BigDecimal.ZERO) <= 0) {
            throw new DomainValidationException("scoring.error.monthlyIncome.invalid");
        }
        if (monthlyDebts == null || monthlyDebts.compareTo(BigDecimal.ZERO) < 0) {
            throw new DomainValidationException("scoring.error.monthlyDebts.invalid");
        }
        currency = currency.trim().toUpperCase();
    }
}
