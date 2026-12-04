package com.smartfinance.smartfinancedriveplatform.analytics.interfaces.rest;

import com.smartfinance.smartfinancedriveplatform.analytics.application.queryservices.ExperimentQueryService;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.queries.ExportExperimentEventsQuery;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.queries.GetExperimentFunnelQuery;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.AnonymizedExperimentEventRow;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentCode;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentFunnelMetrics;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/**
 * REST controller for querying experiment funnel metrics and exporting anonymized telemetry (US-48).
 */
@RestController
@RequestMapping(value = "/api/v1/analytics/experiments", produces = MediaType.APPLICATION_JSON_VALUE)
public class ExperimentAnalyticsController {

    private final ExperimentQueryService experimentQueryService;

    public ExperimentAnalyticsController(ExperimentQueryService experimentQueryService) {
        this.experimentQueryService = experimentQueryService;
    }

    /**
     * GET /api/v1/analytics/experiments/{experimentCode}/funnel
     * Returns aggregated funnel step counts per variant for administrators.
     */
    @GetMapping("/{experimentCode}/funnel")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ExperimentFunnelMetrics> getExperimentFunnel(
            @PathVariable String experimentCode,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to) {
        var metrics = experimentQueryService.handle(new GetExperimentFunnelQuery(
                new ExperimentCode(experimentCode), from, to));
        return ResponseEntity.ok(metrics);
    }

    /**
     * GET /api/v1/analytics/experiments/{experimentCode}/export
     * Exports anonymized experiment events in JSON or CSV format for administrators.
     */
    @GetMapping("/{experimentCode}/export")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> exportExperimentEvents(
            @PathVariable String experimentCode,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "json") String format) {
        List<AnonymizedExperimentEventRow> rows = experimentQueryService.handle(new ExportExperimentEventsQuery(
                new ExperimentCode(experimentCode), from, to));

        if ("csv".equalsIgnoreCase(format)) {
            StringBuilder csv = new StringBuilder("event_id,experiment_code,variant,participant_hash,event_name,platform,occurred_at\n");
            for (AnonymizedExperimentEventRow row : rows) {
                csv.append(row.eventId()).append(',')
                        .append(row.experimentCode()).append(',')
                        .append(row.variant()).append(',')
                        .append(row.anonymizedParticipantHash()).append(',')
                        .append(row.eventName()).append(',')
                        .append(row.platform()).append(',')
                        .append(row.occurredAt()).append('\n');
            }
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + experimentCode.toUpperCase() + "-events.csv\"")
                    .contentType(MediaType.parseMediaType("text/csv"))
                    .body(csv.toString());
        }
        return ResponseEntity.ok(rows);
    }
}
