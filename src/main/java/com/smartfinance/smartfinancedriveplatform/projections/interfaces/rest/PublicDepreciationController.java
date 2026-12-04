package com.smartfinance.smartfinancedriveplatform.projections.interfaces.rest;

import com.smartfinance.smartfinancedriveplatform.catalog.application.queryservices.VehicleQueryService;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.queries.GetVehicleByIdQuery;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.valueobjects.VehicleId;
import com.smartfinance.smartfinancedriveplatform.projections.application.queryservices.DepreciationProjectionQueryService;
import com.smartfinance.smartfinancedriveplatform.projections.domain.model.queries.GetDepreciationProjectionsByVehicleIdQuery;
import com.smartfinance.smartfinancedriveplatform.projections.interfaces.rest.resources.VehicleDepreciationSummaryResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/**
 * Public REST controller providing 3-year vehicle depreciation summaries for buyers and visitors (US-37, US-38).
 */
@RestController
@RequestMapping(value = "/api/v1/depreciation-projections/public", produces = MediaType.APPLICATION_JSON_VALUE)
public class PublicDepreciationController {

    private static final BigDecimal DEFAULT_ANNUAL_DEPRECIATION_RATE = new BigDecimal("15.00");

    private final DepreciationProjectionQueryService projectionQueryService;
    private final VehicleQueryService vehicleQueryService;

    public PublicDepreciationController(
            DepreciationProjectionQueryService projectionQueryService,
            VehicleQueryService vehicleQueryService) {
        this.projectionQueryService = projectionQueryService;
        this.vehicleQueryService = vehicleQueryService;
    }

    /**
     * GET /api/v1/depreciation-projections/public/vehicle/{vehicleId}
     * Returns the 3-year depreciation summary for a vehicle without requiring dealer ownership.
     */
    @GetMapping("/vehicle/{vehicleId}")
    public ResponseEntity<VehicleDepreciationSummaryResource> getPublicVehicleSummary(@PathVariable String vehicleId) {
        var existing = projectionQueryService.handle(new GetDepreciationProjectionsByVehicleIdQuery(vehicleId));
        if (!existing.isEmpty()) {
            var latest = existing.get(0);
            return ResponseEntity.ok(new VehicleDepreciationSummaryResource(
                    vehicleId,
                    true,
                    latest.getInitialVehiclePrice().currency(),
                    latest.getInitialVehiclePrice().amount(),
                    latest.getAnnualDepreciationRate().value(),
                    latest.getProjectedValue3Years().amount(),
                    null
            ));
        }

        UUID uuid;
        try {
            uuid = UUID.fromString(vehicleId);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().build();
        }

        var vehicleOpt = vehicleQueryService.handle(new GetVehicleByIdQuery(new VehicleId(uuid)));
        if (vehicleOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        var vehicle = vehicleOpt.get();
        BigDecimal price = vehicle.getPrice().amount();
        BigDecimal retentionFactor = BigDecimal.ONE.subtract(DEFAULT_ANNUAL_DEPRECIATION_RATE.divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP));
        BigDecimal projected3Years = price.multiply(retentionFactor.pow(3)).setScale(2, RoundingMode.HALF_UP);

        return ResponseEntity.ok(new VehicleDepreciationSummaryResource(
                vehicleId,
                true,
                vehicle.getPrice().currency(),
                price.setScale(2, RoundingMode.HALF_UP),
                DEFAULT_ANNUAL_DEPRECIATION_RATE,
                projected3Years,
                null
        ));
    }
}
