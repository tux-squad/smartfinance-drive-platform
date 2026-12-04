package com.smartfinance.smartfinancedriveplatform.analytics.infrastructure.persistence.jpa.adapters;

import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.aggregates.ExperimentEvent;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.EventId;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.EventName;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentCode;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ParticipantId;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.repositories.ExperimentEventRepository;
import com.smartfinance.smartfinancedriveplatform.analytics.infrastructure.persistence.jpa.entities.ExperimentEventJPAEntity;
import com.smartfinance.smartfinancedriveplatform.analytics.infrastructure.persistence.jpa.repositories.SpringDataExperimentEventRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/**
 * Persistence adapter implementing {@link ExperimentEventRepository} via Spring Data JPA.
 */
@Component
public class ExperimentEventRepositoryAdapter implements ExperimentEventRepository {

    private final SpringDataExperimentEventRepository repository;

    public ExperimentEventRepositoryAdapter(SpringDataExperimentEventRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean existsByEventId(EventId eventId) {
        return repository.existsById(eventId.value());
    }

    @Override
    public ExperimentEvent save(ExperimentEvent event) {
        ExperimentEventJPAEntity entity = new ExperimentEventJPAEntity();
        entity.setEventId(event.getEventId().value());
        entity.setExperimentCode(event.getExperimentCode().value());
        entity.setVariant(event.getVariant());
        entity.setParticipantId(event.getParticipantId().value());
        entity.setEventName(event.getEventName().value());
        entity.setPlatform(event.getPlatform());
        entity.setMetadataJson(event.getMetadataJson());
        entity.setOccurredAt(event.getOccurredAt());
        return toDomain(repository.save(entity));
    }

    @Override
    public List<ExperimentEvent> findByExperimentCode(ExperimentCode experimentCode) {
        return repository.findByExperimentCodeOrderByOccurredAtAsc(experimentCode.value()).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<ExperimentEvent> findByExperimentCodeAndOccurredAtBetween(ExperimentCode experimentCode, Instant from, Instant to) {
        return repository.findByExperimentCodeAndOccurredAtBetweenOrderByOccurredAtAsc(experimentCode.value(), from, to)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    private ExperimentEvent toDomain(ExperimentEventJPAEntity entity) {
        return new ExperimentEvent(
                new EventId(entity.getEventId()),
                new ExperimentCode(entity.getExperimentCode()),
                entity.getVariant(),
                new ParticipantId(entity.getParticipantId()),
                new EventName(entity.getEventName()),
                entity.getPlatform(),
                entity.getMetadataJson(),
                entity.getOccurredAt()
        );
    }
}
