package com.smartfinance.smartfinancedriveplatform.analytics.infrastructure.persistence.jpa.repositories;

import com.smartfinance.smartfinancedriveplatform.analytics.infrastructure.persistence.jpa.entities.ExperimentEventJPAEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link ExperimentEventJPAEntity}.
 */
@Repository
public interface SpringDataExperimentEventRepository extends JpaRepository<ExperimentEventJPAEntity, UUID> {

    List<ExperimentEventJPAEntity> findByExperimentCodeOrderByOccurredAtAsc(String experimentCode);

    List<ExperimentEventJPAEntity> findByExperimentCodeAndOccurredAtBetweenOrderByOccurredAtAsc(
            String experimentCode, Instant from, Instant to);
}
