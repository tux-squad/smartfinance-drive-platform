package com.smartfinance.smartfinancedriveplatform.crm.interfaces.rest;

import com.smartfinance.smartfinancedriveplatform.catalog.application.queryservices.VehicleQueryService;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.queries.GetVehicleByIdQuery;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.valueobjects.VehicleId;
import com.smartfinance.smartfinancedriveplatform.crm.application.commandservices.CrmCommandService;
import com.smartfinance.smartfinancedriveplatform.crm.domain.model.commands.CreateProspectCommand;
import com.smartfinance.smartfinancedriveplatform.crm.interfaces.rest.resources.ProspectResource;
import com.smartfinance.smartfinancedriveplatform.crm.interfaces.rest.transform.ProspectResourceFromEntityAssembler;
import com.smartfinance.smartfinancedriveplatform.financing.application.queryservices.SimulationQueryService;
import com.smartfinance.smartfinancedriveplatform.financing.domain.model.queries.GetSimulationByIdQuery;
import com.smartfinance.smartfinancedriveplatform.financing.domain.model.valueobjects.SimulationId;
import com.smartfinance.smartfinancedriveplatform.profiles.application.queryservices.ProfileQueryService;
import com.smartfinance.smartfinancedriveplatform.profiles.domain.model.queries.GetProfileByUserIdQuery;
import com.smartfinance.smartfinancedriveplatform.profiles.domain.model.valueobjects.UserId;
import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;
import com.smartfinance.smartfinancedriveplatform.shared.infrastructure.security.SecurityUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * REST controller allowing dealerships to contact a consenting buyer from a vehicle simulation (US-32).
 */
@RestController
@RequestMapping(value = "/api/v1/dealers/me/prospects/from-simulation", produces = MediaType.APPLICATION_JSON_VALUE)
public class DealerSimulationLeadsController {

    private final SimulationQueryService simulationQueryService;
    private final VehicleQueryService vehicleQueryService;
    private final ProfileQueryService profileQueryService;
    private final CrmCommandService crmCommandService;

    public DealerSimulationLeadsController(
            SimulationQueryService simulationQueryService,
            VehicleQueryService vehicleQueryService,
            ProfileQueryService profileQueryService,
            CrmCommandService crmCommandService) {
        this.simulationQueryService = simulationQueryService;
        this.vehicleQueryService = vehicleQueryService;
        this.profileQueryService = profileQueryService;
        this.crmCommandService = crmCommandService;
    }

    /**
     * POST /api/v1/dealers/me/prospects/from-simulation/{simulationId}
     * Creates a CRM prospect from a consenting buyer's simulation on the dealer's vehicle.
     */
    @PostMapping("/{simulationId}")
    @PreAuthorize("hasAnyRole('DEALER', 'ADMIN')")
    public ResponseEntity<ProspectResource> contactBuyerFromSimulation(@PathVariable UUID simulationId) {
        String currentUserId = SecurityUtils.getRequiredCurrentUserId();
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        var simulationOpt = simulationQueryService.handle(new GetSimulationByIdQuery(new SimulationId(simulationId)));
        if (simulationOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        var simulation = simulationOpt.get();

        UUID vehicleUuid = UUID.fromString(simulation.getVehicleId());
        var vehicle = vehicleQueryService.handle(new GetVehicleByIdQuery(new VehicleId(vehicleUuid)))
                .orElseThrow(() -> new DomainValidationException("catalog.error.vehicle.notFound"));

        if (!isAdmin && !vehicle.getUserId().value().equals(currentUserId)) {
            throw new AccessDeniedException("iam.error.accessDenied.notOwner");
        }

        if (!simulation.isContactConsent()) {
            throw new DomainValidationException("crm.error.prospect.contactConsentRequired");
        }

        var profile = profileQueryService.handle(new GetProfileByUserIdQuery(new UserId(simulation.getUserId())))
                .orElseThrow(() -> new DomainValidationException("profiles.error.profileNotFound"));

        String phone = (profile.getPhoneCountryCode() != null ? profile.getPhoneCountryCode() : "")
                + (profile.getMobilePhone() != null ? profile.getMobilePhone() : "");

        var command = new CreateProspectCommand(
                vehicle.getUserId().value(),
                simulation.getUserId(),
                profile.getFullLegalNames(),
                profile.getEmail(),
                phone,
                vehicleUuid,
                null
        );

        return crmCommandService.handle(command)
                .map(p -> new ResponseEntity<>(ProspectResourceFromEntityAssembler.toResourceFromEntity(p), HttpStatus.CREATED))
                .orElseGet(() -> ResponseEntity.badRequest().build());
    }
}
