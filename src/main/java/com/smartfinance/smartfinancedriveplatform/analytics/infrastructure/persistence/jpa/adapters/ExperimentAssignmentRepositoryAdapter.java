package com.smartfinance.smartfinancedriveplatform.analytics.infrastructure.persistence.jpa.adapters;

import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.aggregates.ExperimentAssignment;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentCode;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ParticipantId;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.repositories.ExperimentAssignmentRepository;
import com.smartfinance.smartfinancedriveplatform.analytics.infrastructure.persistence.jpa.entities.ExperimentAssignmentJPAEntity;
import com.smartfinance.smartfinancedriveplatform.analytics.infrastructure.persistence.jpa.repositories.SpringDataExperimentAssignmentRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Persistence adapter implementing {@link ExperimentAssignmentRepository} via Spring Data JPA.
 */
@Component
public class ExperimentAssignmentRepositoryAdapter implements ExperimentAssignmentRepository {

    private final SpringDataExperimentAssignmentRepository repository;

    public ExperimentAssignmentRepositoryAdapter(SpringDataExperimentAssignmentRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<ExperimentAssignment> findByParticipantIdAndExperimentCode(ParticipantId participantId, ExperimentCode experimentCode) {
        return repository.findByParticipantIdAndExperimentCode(participantId.value(), experimentCode.value())
                .map(this::toDomain);
    }

    @Override
    public List<ExperimentAssignment> findByParticipantId(ParticipantId participantId) {
        return repository.findByParticipantId(participantId.value()).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public ExperimentAssignment save(ExperimentAssignment assignment) {
        ExperimentAssignmentJPAEntity entity = new ExperimentAssignmentJPAEntity();
        entity.setId(assignment.getId());
        entity.setParticipantId(assignment.getParticipantId().value());
        entity.setExperimentCode(assignment.getExperimentCode().value());
        entity.setVariant(assignment.getVariant());
        entity.setAssignedAt(assignment.getAssignedAt());
        return toDomain(repository.save(entity));
    }

    private ExperimentAssignment toDomain(ExperimentAssignmentJPAEntity entity) {
        return new ExperimentAssignment(
                entity.getId(),
                new ParticipantId(entity.getParticipantId()),
                new ExperimentCode(entity.getExperimentCode()),
                entity.getVariant(),
                entity.getAssignedAt()
        );
    }
}
