package com.smartfinance.smartfinancedriveplatform.analytics.infrastructure.persistence.jpa.repositories;

import com.smartfinance.smartfinancedriveplatform.analytics.infrastructure.persistence.jpa.entities.ExperimentAssignmentJPAEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link ExperimentAssignmentJPAEntity}.
 */
@Repository
public interface SpringDataExperimentAssignmentRepository extends JpaRepository<ExperimentAssignmentJPAEntity, UUID> {

    Optional<ExperimentAssignmentJPAEntity> findByParticipantIdAndExperimentCode(String participantId, String experimentCode);

    List<ExperimentAssignmentJPAEntity> findByParticipantId(String participantId);
}
