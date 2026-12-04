package com.smartfinance.smartfinancedriveplatform.financing.interfaces.rest;

import com.smartfinance.smartfinancedriveplatform.financing.domain.model.valueobjects.SimulationId;
import com.smartfinance.smartfinancedriveplatform.financing.domain.repositories.SimulationRepository;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

/**
 * REST controller for updating buyer contact consent on a saved simulation (US-32).
 */
@RestController
@RequestMapping(value = "/api/v1/simulations/{id}/contact-consent", produces = MediaType.APPLICATION_JSON_VALUE)
public class SimulationContactConsentController {

    private final SimulationRepository simulationRepository;

    public SimulationContactConsentController(SimulationRepository simulationRepository) {
        this.simulationRepository = simulationRepository;
    }

    /**
     * PATCH /api/v1/simulations/{id}/contact-consent?consent=true
     * Records whether the buyer consents to be contacted by the vehicle's dealership.
     */
    @PatchMapping
    @PreAuthorize("hasRole('ADMIN') or @ownershipChecker.isSimulationOwner(#id, authentication)")
    public ResponseEntity<Map<String, Object>> updateContactConsent(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "true") boolean consent) {
        var simulationOpt = simulationRepository.findById(new SimulationId(id));
        if (simulationOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        var updated = simulationOpt.get().withContactConsent(consent);
        simulationRepository.save(updated);
        return ResponseEntity.ok(Map.of(
                "simulationId", id.toString(),
                "contactConsent", consent
        ));
    }
}
