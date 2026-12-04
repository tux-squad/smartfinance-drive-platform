package com.smartfinance.smartfinancedriveplatform.analytics.infrastructure.scheduling;

import com.smartfinance.smartfinancedriveplatform.analytics.application.internal.queryservices.DealerVehicleInsightsService;
import com.smartfinance.smartfinancedriveplatform.analytics.interfaces.rest.resources.DealerVehicleMetricResource;
import com.smartfinance.smartfinancedriveplatform.iam.application.outboundservices.EmailSenderService;
import com.smartfinance.smartfinancedriveplatform.partners.domain.model.aggregates.Dealership;
import com.smartfinance.smartfinancedriveplatform.partners.domain.repositories.DealershipRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Scheduled weekly digest dispatching per-vehicle engagement summaries to active dealerships (US-30).
 */
@Component
public class WeeklyDealerDigestScheduler {

    private static final Logger log = LoggerFactory.getLogger(WeeklyDealerDigestScheduler.class);

    private final DealershipRepository dealershipRepository;
    private final DealerVehicleInsightsService insightsService;
    private final EmailSenderService emailSenderService;

    public WeeklyDealerDigestScheduler(
            DealershipRepository dealershipRepository,
            DealerVehicleInsightsService insightsService,
            EmailSenderService emailSenderService) {
        this.dealershipRepository = dealershipRepository;
        this.insightsService = insightsService;
        this.emailSenderService = emailSenderService;
    }

    @Scheduled(cron = "${app.analytics.weekly-digest-cron:0 0 8 * * MON}")
    public void sendWeeklyDigests() {
        List<Dealership> dealerships = dealershipRepository.findAll(null, PageRequest.of(0, 200)).getContent();
        for (Dealership dealership : dealerships) {
            if (!dealership.isActive() || dealership.getEmail() == null || dealership.getEmail().isBlank() || dealership.getUserId() == null) {
                continue;
            }
            try {
                List<DealerVehicleMetricResource> metrics = insightsService.getMetricsForDealer(dealership.getUserId());
                if (metrics.isEmpty()) {
                    continue;
                }
                String body = buildDigestHtml(dealership.getName(), metrics);
                emailSenderService.sendNotificationEmail(
                        dealership.getEmail(),
                        "SmartFinance Drive - Weekly Vehicle Insights",
                        body
                );
            } catch (Exception ex) {
                log.error("Failed to send weekly digest to dealership [{}]: {}", dealership.getName(), ex.getMessage());
            }
        }
    }

    private String buildDigestHtml(String dealershipName, List<DealerVehicleMetricResource> metrics) {
        StringBuilder sb = new StringBuilder("<h3>Weekly Vehicle Summary - ").append(dealershipName).append("</h3><ul>");
        for (DealerVehicleMetricResource m : metrics) {
            sb.append("<li>").append(m.brand()).append(" ").append(m.model()).append(" (").append(m.manufactureYear()).append("): ")
                    .append(m.simulationsCount()).append(" simulations, ")
                    .append(m.leadsCount()).append(" leads, ")
                    .append(m.testDrivesCount()).append(" test drives</li>");
        }
        sb.append("</ul>");
        return sb.toString();
    }
}
