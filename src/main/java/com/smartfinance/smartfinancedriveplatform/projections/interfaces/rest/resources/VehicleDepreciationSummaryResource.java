package com.smartfinance.smartfinancedriveplatform.projections.interfaces.rest.resources;

import java.math.BigDecimal;

/**
 * REST Response resource representing a buyer-facing 3-year vehicle depreciation summary (US-37, US-38).
 */
public record VehicleDepreciationSummaryResource(
        String vehicleId,
        boolean available,
        String currency,
        BigDecimal initialVehiclePriceAmount,
        BigDecimal annualDepreciationRate,
        BigDecimal projectedValue3YearsAmount,
        String unavailableReason
) {
}
