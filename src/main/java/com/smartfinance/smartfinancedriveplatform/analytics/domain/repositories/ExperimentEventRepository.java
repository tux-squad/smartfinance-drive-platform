package com.smartfinance.smartfinancedriveplatform.analytics.domain.repositories;

import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.aggregates.ExperimentEvent;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.EventId;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentCode;

import java.time.Instant;
import java.util.List;

/**
 * Domain repository port for persisting and querying {@link ExperimentEvent} records.
 */
public interface ExperimentEventRepository {

    boolean existsByEventId(EventId eventId);

    ExperimentEvent save(ExperimentEvent event);

    List<ExperimentEvent> findByExperimentCode(ExperimentCode experimentCode);

    List<ExperimentEvent> findByExperimentCodeAndOccurredAtBetween(ExperimentCode experimentCode, Instant from, Instant to);
}
