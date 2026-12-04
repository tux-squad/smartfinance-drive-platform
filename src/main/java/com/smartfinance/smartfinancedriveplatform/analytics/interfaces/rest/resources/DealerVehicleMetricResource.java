package com.smartfinance.smartfinancedriveplatform.analytics.interfaces.rest.resources;

import java.util.UUID;

/**
 * REST Response resource representing real per-vehicle engagement metrics for a dealership (US-30).
 */
public record DealerVehicleMetricResource(
        UUID vehicleId,
        String brand,
        String model,
        int manufactureYear,
        String status,
        long simulationsCount,
        long leadsCount,
        long testDrivesCount,
        long creditApplicationsCount
) {
}
