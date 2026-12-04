package com.smartfinance.smartfinancedriveplatform.analytics.application.internal;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartfinance.smartfinancedriveplatform.analytics.application.internal.commandservices.ExperimentCommandServiceImpl;
import com.smartfinance.smartfinancedriveplatform.analytics.application.internal.queryservices.ExperimentQueryServiceImpl;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.aggregates.ExperimentAssignment;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.aggregates.ExperimentEvent;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.commands.AssignExperimentVariantCommand;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.commands.IngestExperimentEventCommand;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.queries.ExportExperimentEventsQuery;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.queries.GetExperimentFunnelQuery;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.AnonymizedExperimentEventRow;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.EventId;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.EventName;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentCode;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentFunnelMetrics;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentVariant;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ParticipantId;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.repositories.ExperimentAssignmentRepository;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.repositories.ExperimentEventRepository;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.services.DeterministicHashAssignmentStrategy;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.services.VariantAssignmentStrategy;
import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Experimentation Value Objects & CQRS Services Unit Tests")
class ExperimentServicesUnitTest {

    @Mock
    private ExperimentEventRepository eventRepository;

    @Mock
    private ExperimentAssignmentRepository assignmentRepository;

    private VariantAssignmentStrategy strategy;
    private ExperimentCommandServiceImpl commandService;
    private ExperimentQueryServiceImpl queryService;

    @BeforeEach
    void setUp() {
        strategy = new DeterministicHashAssignmentStrategy();
        commandService = new ExperimentCommandServiceImpl(
                eventRepository, assignmentRepository, strategy, new ObjectMapper());
        queryService = new ExperimentQueryServiceImpl(eventRepository);
    }

    @Test
    @DisplayName("Value Objects should reject nil UUIDs, invalid experiment codes, and non-allowlisted events")
    void valueObjectsEnforceInvariants() {
        assertThrows(DomainValidationException.class,
                () -> new EventId(new UUID(0L, 0L)));
        assertThrows(DomainValidationException.class,
                () -> new ParticipantId("00000000-0000-0000-0000-000000000000"));
        assertThrows(DomainValidationException.class,
                () -> new ExperimentCode("EX99"));
        assertThrows(DomainValidationException.class,
                () -> new EventName("unregistered_event"));
    }

    @Test
    @DisplayName("Event ingestion should be idempotent when eventId already exists")
    void ingestEventIsIdempotent() {
        EventId eventId = EventId.generate();
        when(eventRepository.existsByEventId(eventId)).thenReturn(true);

        boolean result = commandService.handle(new IngestExperimentEventCommand(
                eventId,
                new ExperimentCode("EX01"),
                ExperimentVariant.VARIANT_A,
                new ParticipantId("anon-session-123"),
                new EventName("simulation_saved"),
                "WEB",
                Map.of("step", "2"),
                Instant.now()
        ));

        assertTrue(result);
        verify(eventRepository, never()).save(any());
    }

    @Test
    @DisplayName("Event ingestion should strip forbidden PII keys from metadata")
    void ingestEventStripsPiiMetadata() {
        EventId eventId = EventId.generate();
        when(eventRepository.existsByEventId(eventId)).thenReturn(false);
        when(eventRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        commandService.handle(new IngestExperimentEventCommand(
                eventId,
                new ExperimentCode("EX06"),
                ExperimentVariant.CONTROL,
                new ParticipantId("anon-session-456"),
                new EventName("installment_adjusted"),
                "MOBILE",
                Map.of("email", "secret@test.com", "dni", "12345678", "termMonths", "36"),
                Instant.now()
        ));

        ArgumentCaptor<ExperimentEvent> captor = ArgumentCaptor.forClass(ExperimentEvent.class);
        verify(eventRepository).save(captor.capture());
        String savedJson = captor.getValue().getMetadataJson();
        assertFalse(savedJson.contains("secret@test.com"));
        assertFalse(savedJson.contains("12345678"));
        assertTrue(savedJson.contains("termMonths"));
    }

    @Test
    @DisplayName("Variant assignment should enforce sticky persistence and cross-experiment mutual exclusion")
    void variantAssignmentRespectsStickyAndMutualExclusion() {
        ParticipantId participant = new ParticipantId("participant-xyz-789");
        ExperimentAssignment ex01Treatment = new ExperimentAssignment(
                UUID.randomUUID(), participant, new ExperimentCode("EX01"), ExperimentVariant.VARIANT_A, Instant.now());

        when(assignmentRepository.findByParticipantIdAndExperimentCode(participant, new ExperimentCode("EX02")))
                .thenReturn(Optional.empty());
        when(assignmentRepository.findByParticipantId(participant))
                .thenReturn(List.of(ex01Treatment));
        when(assignmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ExperimentAssignment ex02Assignment = commandService.handle(
                new AssignExperimentVariantCommand(participant, new ExperimentCode("EX02")));

        assertEquals(ExperimentVariant.CONTROL, ex02Assignment.getVariant());
    }

    @Test
    @DisplayName("Funnel query and export should aggregate counts and anonymize participant IDs")
    void funnelAndExportAggregateAndAnonymize() {
        ExperimentCode code = new ExperimentCode("EX01");
        String rawParticipant = "raw-user-identifier-12345";
        ExperimentEvent e1 = new ExperimentEvent(
                EventId.generate(), code, ExperimentVariant.VARIANT_A,
                new ParticipantId(rawParticipant), new EventName("pre_evaluation_started"),
                "WEB", "{}", Instant.now());
        ExperimentEvent e2 = new ExperimentEvent(
                EventId.generate(), code, ExperimentVariant.VARIANT_A,
                new ParticipantId(rawParticipant), new EventName("pre_evaluation_completed"),
                "WEB", "{}", Instant.now());

        when(eventRepository.findByExperimentCode(code)).thenReturn(List.of(e1, e2));

        ExperimentFunnelMetrics funnel = queryService.handle(new GetExperimentFunnelQuery(code, null, null));
        assertEquals(2, funnel.totalEvents());
        assertEquals(1, funnel.uniqueParticipants());
        assertEquals(1L, funnel.stepCountsByVariant().get("VARIANT_A").get("pre_evaluation_started"));

        List<AnonymizedExperimentEventRow> exported = queryService.handle(new ExportExperimentEventsQuery(code, null, null));
        assertEquals(2, exported.size());
        assertNotEquals(rawParticipant, exported.get(0).anonymizedParticipantHash());
        assertEquals(16, exported.get(0).anonymizedParticipantHash().length());
    }
}
