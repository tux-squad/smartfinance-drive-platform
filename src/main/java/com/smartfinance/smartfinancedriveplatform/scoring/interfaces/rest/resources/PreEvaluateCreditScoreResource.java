package com.smartfinance.smartfinancedriveplatform.scoring.interfaces.rest.resources;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * REST Request resource for standalone pre-evaluation before simulating (US-23, US-24, US-44).
 * Income and currency are automatically preloaded from the authenticated user's Profile when omitted.
 */
public record PreEvaluateCreditScoreResource(
        @DecimalMin(value = "0.01", message = "Monthly income must be greater than zero")
        BigDecimal monthlyIncomeAmount,

        @DecimalMin(value = "0.00", message = "Monthly debts cannot be negative")
        BigDecimal monthlyDebtsAmount,

        @Size(min = 3, max = 3, message = "Currency must be a 3-letter ISO code")
        String currency,

        @Min(value = 1, message = "Term must be at least 1 month")
        @Max(value = 120, message = "Term cannot exceed 120 months")
        Integer termMonths,

        @DecimalMin(value = "0.00", message = "Annual rate cannot be negative")
        @DecimalMax(value = "100.00", message = "Annual rate cannot exceed 100%")
        BigDecimal annualEffectiveRate,

        UUID vehicleId
) {
}
