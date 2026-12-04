package com.smartfinance.smartfinancedriveplatform.scoring.domain.services;

import com.smartfinance.smartfinancedriveplatform.financing.domain.model.valueobjects.InstallmentEstimate;
import com.smartfinance.smartfinancedriveplatform.financing.domain.services.InstallmentEstimator;
import com.smartfinance.smartfinancedriveplatform.scoring.domain.model.valueobjects.BorrowingCapacity;
import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("PreEvaluationCalculator & InstallmentEstimator Unit Tests")
class PreEvaluationAndEstimatorUnitTest {

    private final PreEvaluationCalculator preEvaluationCalculator = new PreEvaluationCalculator();
    private final InstallmentEstimator installmentEstimator = new InstallmentEstimator();

    @Test
    @DisplayName("PreEvaluation should cap recommended installment at 30% of net disposable income")
    void preEvaluationCapsRecommendedInstallmentAt30Percent() {
        BorrowingCapacity capacity = preEvaluationCalculator.calculate(
                new BigDecimal("5000.00"),
                new BigDecimal("1000.00"),
                "PEN",
                48,
                new BigDecimal("14.50")
        );

        // Net disposable = 5000 - 1000 = 4000 -> 30% = 1200.00
        assertEquals(new BigDecimal("1200.00"), capacity.recommendedInstallment());
        assertFalse(capacity.overIndebted());
        assertEquals("LOW_RISK", capacity.riskTier());
        assertTrue(capacity.maxBorrowingCapacity().compareTo(BigDecimal.ZERO) > 0);
        assertTrue(capacity.numericScore() >= 300 && capacity.numericScore() <= 950);
    }

    @Test
    @DisplayName("PreEvaluation should flag over-indebtedness when DTI exceeds 35%")
    void preEvaluationFlagsOverIndebtedUser() {
        BorrowingCapacity capacity = preEvaluationCalculator.calculate(
                new BigDecimal("4000.00"),
                new BigDecimal("2000.00"),
                "PEN",
                48,
                null
        );

        assertTrue(capacity.overIndebted());
        assertEquals("HIGH_RISK", capacity.riskTier());
    }

    @Test
    @DisplayName("InstallmentEstimator should compute financed amount and monthly payment without persistence")
    void installmentEstimatorComputesCorrectly() {
        InstallmentEstimate estimate = installmentEstimator.estimate(
                new BigDecimal("80000.00"),
                "PEN",
                new BigDecimal("20.00"),
                48,
                new BigDecimal("12.00")
        );

        assertEquals(new BigDecimal("16000.00"), estimate.downPaymentAmount());
        assertEquals(new BigDecimal("64000.00"), estimate.financedAmount());
        assertTrue(estimate.estimatedMonthlyInstallment().compareTo(new BigDecimal("1600.00")) > 0);
        assertTrue(estimate.estimatedMonthlyInstallment().compareTo(new BigDecimal("1750.00")) < 0);
    }

    @Test
    @DisplayName("InstallmentEstimator should reject invalid vehicle price or down payment")
    void installmentEstimatorValidatesInputs() {
        assertThrows(DomainValidationException.class,
                () -> installmentEstimator.estimate(BigDecimal.ZERO, "PEN", new BigDecimal("20"), 48, null));
        assertThrows(DomainValidationException.class,
                () -> installmentEstimator.estimate(new BigDecimal("50000"), "PEN", new BigDecimal("95"), 48, null));
    }
}
