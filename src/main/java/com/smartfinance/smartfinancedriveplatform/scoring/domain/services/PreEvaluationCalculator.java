package com.smartfinance.smartfinancedriveplatform.scoring.domain.services;

import com.smartfinance.smartfinancedriveplatform.scoring.domain.model.valueobjects.BorrowingCapacity;
import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Pure domain calculator for pre-evaluation borrowing capacity and 30%-capped recommended installment (US-23, US-24).
 */
@Component
public class PreEvaluationCalculator {

    private static final BigDecimal RECOMMENDED_INSTALLMENT_CAP_RATIO = new BigDecimal("0.30");
    private static final BigDecimal OVER_INDEBTED_DTI_THRESHOLD = new BigDecimal("0.35");
    private static final BigDecimal DEFAULT_ANNUAL_RATE_PERCENT = new BigDecimal("14.50");
    private static final int DEFAULT_TERM_MONTHS = 48;

    public BorrowingCapacity calculate(
            BigDecimal monthlyIncome,
            BigDecimal monthlyDebts,
            String currency,
            Integer termMonths,
            BigDecimal annualEffectiveRate) {

        if (monthlyIncome == null || monthlyIncome.compareTo(BigDecimal.ZERO) <= 0) {
            throw new DomainValidationException("scoring.error.monthlyIncome.invalid");
        }

        BigDecimal debts = monthlyDebts != null ? monthlyDebts : BigDecimal.ZERO;
        if (debts.compareTo(BigDecimal.ZERO) < 0) {
            throw new DomainValidationException("scoring.error.monthlyDebts.invalid");
        }

        String resolvedCurrency = (currency != null && !currency.isBlank()) ? currency.trim().toUpperCase() : "PEN";
        int months = (termMonths != null && termMonths >= 1 && termMonths <= 120) ? termMonths : DEFAULT_TERM_MONTHS;
        BigDecimal teaPercent = (annualEffectiveRate != null && annualEffectiveRate.compareTo(BigDecimal.ZERO) >= 0)
                ? annualEffectiveRate
                : DEFAULT_ANNUAL_RATE_PERCENT;

        BigDecimal netDisposable = monthlyIncome.subtract(debts).max(BigDecimal.ZERO);
        BigDecimal recommendedInstallment = netDisposable
                .multiply(RECOMMENDED_INSTALLMENT_CAP_RATIO)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal dtiRatio = debts.divide(monthlyIncome, 4, RoundingMode.HALF_UP);
        boolean overIndebted = dtiRatio.compareTo(OVER_INDEBTED_DTI_THRESHOLD) > 0
                || recommendedInstallment.compareTo(BigDecimal.ZERO) <= 0;

        BigDecimal maxBorrowingCapacity = calculatePresentValue(recommendedInstallment, teaPercent, months);
        int numericScore = calculateNumericScore(dtiRatio);
        String riskTier = resolveRiskTier(dtiRatio);

        return new BorrowingCapacity(
                resolvedCurrency,
                monthlyIncome.setScale(2, RoundingMode.HALF_UP),
                debts.setScale(2, RoundingMode.HALF_UP),
                recommendedInstallment,
                maxBorrowingCapacity,
                dtiRatio,
                numericScore,
                riskTier,
                overIndebted
        );
    }

    private BigDecimal calculatePresentValue(BigDecimal monthlyPayment, BigDecimal teaPercent, int months) {
        if (monthlyPayment.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        double tea = teaPercent.doubleValue() / 100.0;
        if (tea <= 0.0) {
            return monthlyPayment.multiply(BigDecimal.valueOf(months)).setScale(2, RoundingMode.HALF_UP);
        }
        double monthlyRate = Math.pow(1.0 + tea, 1.0 / 12.0) - 1.0;
        double pvFactor = (1.0 - Math.pow(1.0 + monthlyRate, -months)) / monthlyRate;
        return monthlyPayment.multiply(BigDecimal.valueOf(pvFactor), MathContext.DECIMAL64)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private int calculateNumericScore(BigDecimal dtiRatio) {
        // Score range 300..950 inversely proportional to DTI
        double dti = Math.min(1.0, Math.max(0.0, dtiRatio.doubleValue()));
        return (int) Math.round(950.0 - (dti * 650.0));
    }

    private String resolveRiskTier(BigDecimal dtiRatio) {
        if (dtiRatio.compareTo(new BigDecimal("0.20")) <= 0) {
            return "LOW_RISK";
        }
        if (dtiRatio.compareTo(OVER_INDEBTED_DTI_THRESHOLD) <= 0) {
            return "MODERATE_RISK";
        }
        return "HIGH_RISK";
    }
}
