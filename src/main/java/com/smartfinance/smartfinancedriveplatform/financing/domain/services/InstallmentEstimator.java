package com.smartfinance.smartfinancedriveplatform.financing.domain.services;

import com.smartfinance.smartfinancedriveplatform.financing.domain.model.valueobjects.InstallmentEstimate;
import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Pure domain service for calculating lightweight monthly installment estimates without persistence (US-34).
 */
@Component
public class InstallmentEstimator {

    private static final BigDecimal DEFAULT_TEA_PERCENT = new BigDecimal("14.50");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public InstallmentEstimate estimate(
            BigDecimal vehiclePriceAmount,
            String currency,
            BigDecimal downPaymentPercentage,
            int loanTermMonths,
            BigDecimal annualEffectiveRate) {

        if (vehiclePriceAmount == null || vehiclePriceAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new DomainValidationException("financing.error.vehiclePrice.invalid");
        }
        if (downPaymentPercentage == null
                || downPaymentPercentage.compareTo(BigDecimal.ZERO) < 0
                || downPaymentPercentage.compareTo(new BigDecimal("90")) > 0) {
            throw new DomainValidationException("financing.error.downPaymentPercentage.invalid");
        }
        if (loanTermMonths < 1 || loanTermMonths > 120) {
            throw new DomainValidationException("financing.error.loanTerm.invalid");
        }

        String resolvedCurrency = (currency != null && !currency.isBlank()) ? currency.trim().toUpperCase() : "PEN";
        BigDecimal teaPercent = (annualEffectiveRate != null && annualEffectiveRate.compareTo(BigDecimal.ZERO) >= 0)
                ? annualEffectiveRate
                : DEFAULT_TEA_PERCENT;

        BigDecimal downPaymentAmount = vehiclePriceAmount
                .multiply(downPaymentPercentage)
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
        BigDecimal financedAmount = vehiclePriceAmount
                .subtract(downPaymentAmount)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal monthlyPayment = calculateAnnuityPayment(financedAmount, teaPercent, loanTermMonths);

        return new InstallmentEstimate(
                resolvedCurrency,
                vehiclePriceAmount.setScale(2, RoundingMode.HALF_UP),
                downPaymentPercentage.setScale(2, RoundingMode.HALF_UP),
                downPaymentAmount,
                financedAmount,
                loanTermMonths,
                teaPercent.setScale(2, RoundingMode.HALF_UP),
                monthlyPayment
        );
    }

    private BigDecimal calculateAnnuityPayment(BigDecimal principal, BigDecimal teaPercent, int months) {
        if (principal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        double tea = teaPercent.doubleValue() / 100.0;
        if (tea <= 0.0) {
            return principal.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
        }
        double monthlyRate = Math.pow(1.0 + tea, 1.0 / 12.0) - 1.0;
        double factor = (monthlyRate * Math.pow(1.0 + monthlyRate, months))
                / (Math.pow(1.0 + monthlyRate, months) - 1.0);
        return principal.multiply(BigDecimal.valueOf(factor), MathContext.DECIMAL64)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
