package com.smartfinance.smartfinancedriveplatform.analytics.interfaces.rest;

import com.smartfinance.smartfinancedriveplatform.analytics.application.internal.queryservices.DealerVehicleInsightsService;
import com.smartfinance.smartfinancedriveplatform.analytics.interfaces.rest.resources.DealerVehicleMetricResource;
import com.smartfinance.smartfinancedriveplatform.shared.infrastructure.security.SecurityUtils;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for per-vehicle dealership engagement metrics (US-30).
 */
@RestController
@RequestMapping(value = "/api/v1/analytics/dealer/vehicles", produces = MediaType.APPLICATION_JSON_VALUE)
public class DealerVehicleMetricsController {

    private final DealerVehicleInsightsService dealerVehicleInsightsService;

    public DealerVehicleMetricsController(DealerVehicleInsightsService dealerVehicleInsightsService) {
        this.dealerVehicleInsightsService = dealerVehicleInsightsService;
    }

    /**
     * GET /api/v1/analytics/dealer/vehicles
     * Returns factual per-vehicle simulation, lead, test-drive, and credit application counts.
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or (hasRole('DEALER') and (#dealerUserId == null or #dealerUserId.isBlank() or @ownershipChecker.isUserSelfStr(#dealerUserId, authentication)))")
    public ResponseEntity<List<DealerVehicleMetricResource>> getPerVehicleMetrics(
            @RequestParam(required = false) String dealerUserId) {
        String targetDealerId = (dealerUserId != null && !dealerUserId.isBlank())
                ? dealerUserId.trim()
                : SecurityUtils.getRequiredCurrentUserId();
        return ResponseEntity.ok(dealerVehicleInsightsService.getMetricsForDealer(targetDealerId));
    }
}
