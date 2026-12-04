package com.smartfinance.smartfinancedriveplatform.analytics.application.internal.commandservices;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartfinance.smartfinancedriveplatform.analytics.application.commandservices.ExperimentCommandService;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.aggregates.ExperimentAssignment;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.aggregates.ExperimentEvent;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.commands.AssignExperimentVariantCommand;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.commands.IngestExperimentEventCommand;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentVariant;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.repositories.ExperimentAssignmentRepository;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.repositories.ExperimentEventRepository;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.services.VariantAssignmentStrategy;
import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * CQRS command service implementation for idempotent experiment event ingestion and sticky variant assignment.
 */
@Service
public class ExperimentCommandServiceImpl implements ExperimentCommandService {

    private static final Logger log = LoggerFactory.getLogger(ExperimentCommandServiceImpl.class);

    private static final Set<String> FORBIDDEN_PII_KEYS = Set.of(
            "email", "dni", "nationalid", "phone", "mobilephone", "fullname", "password", "token", "address", "freetext"
    );

    private static final Map<String, Set<String>> MUTUALLY_EXCLUSIVE_EXPERIMENTS = Map.of(
            "EX01", Set.of("EX02"),
            "EX02", Set.of("EX01"),
            "EX06", Set.of("EX07"),
            "EX07", Set.of("EX06")
    );

    private final ExperimentEventRepository eventRepository;
    private final ExperimentAssignmentRepository assignmentRepository;
    private final VariantAssignmentStrategy assignmentStrategy;
    private final ObjectMapper objectMapper;

    public ExperimentCommandServiceImpl(
            ExperimentEventRepository eventRepository,
            ExperimentAssignmentRepository assignmentRepository,
            VariantAssignmentStrategy assignmentStrategy,
            ObjectMapper objectMapper) {
        this.eventRepository = eventRepository;
        this.assignmentRepository = assignmentRepository;
        this.assignmentStrategy = assignmentStrategy;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public boolean handle(IngestExperimentEventCommand command) {
        if (command == null || command.eventId() == null) {
            throw new DomainValidationException("analytics.error.eventId.required");
        }

        if (eventRepository.existsByEventId(command.eventId())) {
            log.debug("Duplicate experiment event [{}] ignored idempotently", command.eventId().value());
            return true;
        }

        String sanitizedMetadata = sanitizeMetadata(command.metadata());
        ExperimentEvent event = new ExperimentEvent(
                command.eventId(),
                command.experimentCode(),
                command.variant(),
                command.participantId(),
                command.eventName(),
                command.platform(),
                sanitizedMetadata,
                command.occurredAt()
        );
        eventRepository.save(event);
        return true;
    }

    @Override
    @Transactional
    public ExperimentAssignment handle(AssignExperimentVariantCommand command) {
        if (command == null || command.participantId() == null || command.experimentCode() == null) {
            throw new DomainValidationException("analytics.error.experimentAssignment.incomplete");
        }

        var existing = assignmentRepository.findByParticipantIdAndExperimentCode(
                command.participantId(), command.experimentCode());
        if (existing.isPresent()) {
            return existing.get();
        }

        ExperimentVariant assignedVariant = resolveVariantWithMutualExclusion(command);
        ExperimentAssignment assignment = new ExperimentAssignment(
                null,
                command.participantId(),
                command.experimentCode(),
                assignedVariant,
                null
        );
        return assignmentRepository.save(assignment);
    }

    private ExperimentVariant resolveVariantWithMutualExclusion(AssignExperimentVariantCommand command) {
        Set<String> exclusiveCodes = MUTUALLY_EXCLUSIVE_EXPERIMENTS.getOrDefault(
                command.experimentCode().value(), Set.of());
        if (!exclusiveCodes.isEmpty()) {
            List<ExperimentAssignment> existingAssignments = assignmentRepository.findByParticipantId(command.participantId());
            boolean hasActiveExclusiveTreatment = existingAssignments.stream()
                    .anyMatch(a -> exclusiveCodes.contains(a.getExperimentCode().value())
                            && a.getVariant() != ExperimentVariant.CONTROL);
            if (hasActiveExclusiveTreatment) {
                return ExperimentVariant.CONTROL;
            }
        }
        return assignmentStrategy.assignVariant(command.participantId(), command.experimentCode());
    }

    private String sanitizeMetadata(Map<String, String> metadata) {
        if (metadata == null || metadata.isEmpty()) {
            return "{}";
        }
        Map<String, String> clean = new LinkedHashMap<>();
        metadata.forEach((key, value) -> {
            if (key != null && !key.isBlank() && value != null) {
                String normalizedKey = key.trim().toLowerCase().replaceAll("[^a-z0-9_]", "");
                if (!FORBIDDEN_PII_KEYS.contains(normalizedKey) && value.length() <= 120) {
                    clean.put(key.trim(), value.trim());
                }
            }
        });
        try {
            return objectMapper.writeValueAsString(clean);
        } catch (JsonProcessingException ex) {
            throw new DomainValidationException("analytics.error.metadata.invalid");
        }
    }
}
