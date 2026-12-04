package com.smartfinance.smartfinancedriveplatform.analytics.interfaces.rest;

import com.smartfinance.smartfinancedriveplatform.analytics.application.commandservices.ExperimentCommandService;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.aggregates.ExperimentAssignment;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.commands.AssignExperimentVariantCommand;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.commands.IngestExperimentEventCommand;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.EventId;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.EventName;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentCode;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentVariant;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ParticipantId;
import com.smartfinance.smartfinancedriveplatform.analytics.interfaces.rest.resources.AssignExperimentVariantResource;
import com.smartfinance.smartfinancedriveplatform.analytics.interfaces.rest.resources.ExperimentAssignmentResource;
import com.smartfinance.smartfinancedriveplatform.analytics.interfaces.rest.resources.IngestExperimentEventResource;
import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * REST controller for public experiment variant assignment (US-49) and idempotent event ingestion (US-46).
 */
@RestController
@RequestMapping(value = "/api/v1/experiments", produces = MediaType.APPLICATION_JSON_VALUE)
public class ExperimentsController {

    private final ExperimentCommandService experimentCommandService;

    public ExperimentsController(ExperimentCommandService experimentCommandService) {
        this.experimentCommandService = experimentCommandService;
    }

    /**
     * POST /api/v1/experiments/events
     * Ingests an experiment telemetry event idempotently and returns 202 Accepted.
     */
    @PostMapping("/events")
    public ResponseEntity<Map<String, String>> ingestEvent(@Valid @RequestBody IngestExperimentEventResource resource) {
        ExperimentVariant variant;
        try {
            variant = ExperimentVariant.valueOf(resource.variant().trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new DomainValidationException("analytics.error.variant.invalid");
        }

        IngestExperimentEventCommand command = new IngestExperimentEventCommand(
                EventId.fromString(resource.eventId()),
                new ExperimentCode(resource.experimentCode()),
                variant,
                new ParticipantId(resource.participantId()),
                new EventName(resource.eventName()),
                resource.platform(),
                resource.metadata(),
                resource.occurredAt()
        );
        experimentCommandService.handle(command);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of(
                "status", "accepted",
                "eventId", command.eventId().value().toString()
        ));
    }

    /**
     * POST /api/v1/experiments/assignments
     * Assigns or returns the sticky variant for a participant in an experiment.
     */
    @PostMapping("/assignments")
    public ResponseEntity<ExperimentAssignmentResource> assignVariant(
            @Valid @RequestBody AssignExperimentVariantResource resource) {
        AssignExperimentVariantCommand command = new AssignExperimentVariantCommand(
                new ParticipantId(resource.participantId()),
                new ExperimentCode(resource.experimentCode())
        );
        ExperimentAssignment assignment = experimentCommandService.handle(command);
        return ResponseEntity.ok(new ExperimentAssignmentResource(
                assignment.getId(),
                assignment.getParticipantId().value(),
                assignment.getExperimentCode().value(),
                assignment.getVariant().name(),
                assignment.getAssignedAt()
        ));
    }
}
