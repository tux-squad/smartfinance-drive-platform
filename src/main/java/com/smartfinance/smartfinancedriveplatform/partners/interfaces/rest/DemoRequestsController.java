package com.smartfinance.smartfinancedriveplatform.partners.interfaces.rest;

import com.smartfinance.smartfinancedriveplatform.partners.domain.model.aggregates.DemoRequest;
import com.smartfinance.smartfinancedriveplatform.partners.domain.repositories.DemoRequestRepository;
import com.smartfinance.smartfinancedriveplatform.partners.interfaces.rest.resources.CreateDemoRequestResource;
import com.smartfinance.smartfinancedriveplatform.partners.interfaces.rest.resources.DemoRequestResource;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for public B2B dealership demo requests (US-28).
 */
@RestController
@RequestMapping(value = "/api/v1/partners/demo-requests", produces = MediaType.APPLICATION_JSON_VALUE)
public class DemoRequestsController {

    private final DemoRequestRepository demoRequestRepository;

    public DemoRequestsController(DemoRequestRepository demoRequestRepository) {
        this.demoRequestRepository = demoRequestRepository;
    }

    /**
     * POST /api/v1/partners/demo-requests
     * Registers a commercial demo request from a prospective dealership without charge or commitment.
     */
    @PostMapping
    public ResponseEntity<DemoRequestResource> createDemoRequest(@Valid @RequestBody CreateDemoRequestResource resource) {
        DemoRequest saved = demoRequestRepository.save(new DemoRequest(
                null,
                resource.contactName(),
                resource.dealershipName(),
                resource.dealershipType(),
                resource.email(),
                resource.phone(),
                resource.planId(),
                resource.notes(),
                "PENDING",
                null
        ));
        return ResponseEntity.status(HttpStatus.CREATED).body(toResource(saved));
    }

    /**
     * GET /api/v1/partners/demo-requests
     * Lists all B2B demo requests for administrators.
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<DemoRequestResource>> getAllDemoRequests() {
        return ResponseEntity.ok(demoRequestRepository.findAll().stream()
                .map(this::toResource)
                .toList());
    }

    private DemoRequestResource toResource(DemoRequest req) {
        return new DemoRequestResource(
                req.getId(),
                req.getContactName(),
                req.getDealershipName(),
                req.getDealershipType(),
                req.getEmail(),
                req.getStatus(),
                true,
                "Demo request registered with no charge or commitment.",
                req.getCreatedAt()
        );
    }
}
