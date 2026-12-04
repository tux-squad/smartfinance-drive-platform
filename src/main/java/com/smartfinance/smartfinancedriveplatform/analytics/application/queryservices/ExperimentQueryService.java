package com.smartfinance.smartfinancedriveplatform.analytics.application.queryservices;

import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.queries.ExportExperimentEventsQuery;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.queries.GetExperimentFunnelQuery;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.AnonymizedExperimentEventRow;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentFunnelMetrics;

import java.util.List;

/**
 * Application query service for experiment funnel analytics and anonymized exports.
 */
public interface ExperimentQueryService {

    ExperimentFunnelMetrics handle(GetExperimentFunnelQuery query);

    List<AnonymizedExperimentEventRow> handle(ExportExperimentEventsQuery query);
}
