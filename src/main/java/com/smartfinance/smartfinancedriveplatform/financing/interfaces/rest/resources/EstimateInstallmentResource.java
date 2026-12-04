package com.smartfinance.smartfinancedriveplatform.financing.interfaces.rest.resources;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * REST Request resource for lightweight installment estimation on a vehicle card (US-34).
 */
public record EstimateInstallmentResource(
        @NotNull(message = "Vehicle price is required")
        @DecimalMin(value = "0.01", message = "Vehicle price must be greater than zero")
        BigDecimal vehiclePriceAmount,

        @NotBlank(message = "Currency is required")
        @Size(min = 3, max = 3, message = "Currency must be a 3-letter ISO code")
        String currency,

        @NotNull(message = "Down payment percentage is required")
        @DecimalMin(value = "0.00", message = "Down payment percentage cannot be negative")
        @DecimalMax(value = "90.00", message = "Down payment percentage cannot exceed 90%")
        BigDecimal downPaymentPercentage,

        @Min(value = 1, message = "Loan term must be at least 1 month")
        @Max(value = 120, message = "Loan term cannot exceed 120 months")
        int loanTermMonths,

        @DecimalMin(value = "0.00", message = "Annual rate cannot be negative")
        @DecimalMax(value = "100.00", message = "Annual rate cannot exceed 100%")
        BigDecimal annualEffectiveRate
) {
}
