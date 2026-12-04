package com.smartfinance.smartfinancedriveplatform.catalog.interfaces.rest;

import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.aggregates.VehicleActionLog;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.repositories.VehicleActionLogRepository;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for viewing dealership inventory action logs and daysOnLot metrics (US-31).
 */
@RestController
@RequestMapping(value = "/api/v1/vehicles/{vehicleId}/actions", produces = MediaType.APPLICATION_JSON_VALUE)
public class VehicleActionsController {

    private final VehicleActionLogRepository actionLogRepository;

    public VehicleActionsController(VehicleActionLogRepository actionLogRepository) {
        this.actionLogRepository = actionLogRepository;
    }

    /**
     * GET /api/v1/vehicles/{vehicleId}/actions
     * Returns chronological action history (price updates, SOLD status & daysOnLot) for a vehicle.
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or @ownershipChecker.isVehicleOwner(#vehicleId, authentication)")
    public ResponseEntity<List<VehicleActionLog>> getVehicleActions(@PathVariable UUID vehicleId) {
        return ResponseEntity.ok(actionLogRepository.findByVehicleIdOrderByOccurredAtDesc(vehicleId));
    }
}
