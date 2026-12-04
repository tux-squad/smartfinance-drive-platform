package com.smartfinance.smartfinancedriveplatform.analytics.application.internal.queryservices;

import com.smartfinance.smartfinancedriveplatform.analytics.application.queryservices.ExperimentQueryService;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.aggregates.ExperimentEvent;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.queries.ExportExperimentEventsQuery;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.queries.GetExperimentFunnelQuery;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.AnonymizedExperimentEventRow;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentCode;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentFunnelMetrics;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.repositories.ExperimentEventRepository;
import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * CQRS query service implementation for experiment funnel metrics and anonymized event exports.
 */
@Service
public class ExperimentQueryServiceImpl implements ExperimentQueryService {

    private final ExperimentEventRepository eventRepository;

    public ExperimentQueryServiceImpl(ExperimentEventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public ExperimentFunnelMetrics handle(GetExperimentFunnelQuery query) {
        if (query == null || query.experimentCode() == null) {
            throw new DomainValidationException("analytics.error.experimentCode.required");
        }

        List<ExperimentEvent> events = loadEvents(query.experimentCode(), query.from(), query.to());
        long uniqueParticipants = events.stream()
                .map(e -> e.getParticipantId().value())
                .distinct()
                .count();

        Map<String, Map<String, Long>> stepCountsByVariant = new LinkedHashMap<>();
        for (ExperimentEvent event : events) {
            stepCountsByVariant
                    .computeIfAbsent(event.getVariant().name(), ignored -> new LinkedHashMap<>())
                    .merge(event.getEventName().value(), 1L, Long::sum);
        }

        return new ExperimentFunnelMetrics(
                query.experimentCode().value(),
                events.size(),
                uniqueParticipants,
                stepCountsByVariant
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<AnonymizedExperimentEventRow> handle(ExportExperimentEventsQuery query) {
        if (query == null || query.experimentCode() == null) {
            throw new DomainValidationException("analytics.error.experimentCode.required");
        }

        return loadEvents(query.experimentCode(), query.from(), query.to()).stream()
                .map(e -> new AnonymizedExperimentEventRow(
                        e.getEventId().value(),
                        e.getExperimentCode().value(),
                        e.getVariant().name(),
                        anonymizeParticipant(e.getParticipantId().value()),
                        e.getEventName().value(),
                        e.getPlatform(),
                        e.getMetadataJson(),
                        e.getOccurredAt()
                ))
                .toList();
    }

    private List<ExperimentEvent> loadEvents(ExperimentCode code, Instant from, Instant to) {
        if (from != null && to != null) {
            return eventRepository.findByExperimentCodeAndOccurredAtBetween(code, from, to);
        }
        return eventRepository.findByExperimentCode(code);
    }

    private String anonymizeParticipant(String rawParticipantId) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawParticipantId.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash).substring(0, 16);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }
}
