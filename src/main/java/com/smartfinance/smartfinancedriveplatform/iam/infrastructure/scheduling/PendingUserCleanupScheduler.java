package com.smartfinance.smartfinancedriveplatform.iam.infrastructure.scheduling;

import com.smartfinance.smartfinancedriveplatform.iam.domain.repositories.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Scheduled maintenance job that purges unverified pending user accounts
 * whose verification TTL has expired.
 */
@Component
public class PendingUserCleanupScheduler {

    private static final Logger log = LoggerFactory.getLogger(PendingUserCleanupScheduler.class);

    private final UserRepository userRepository;
    private final long pendingTtlHours;

    public PendingUserCleanupScheduler(
            UserRepository userRepository,
            @Value("${app.iam.pending-ttl-hours:24}") long pendingTtlHours) {
        this.userRepository = userRepository;
        this.pendingTtlHours = pendingTtlHours;
    }

    @Scheduled(fixedDelayString = "${app.iam.pending-cleanup-interval-ms:3600000}")
    @Transactional
    public void purgeExpiredPendingUsers() {
        Instant cutoff = Instant.now().minus(pendingTtlHours, ChronoUnit.HOURS);
        int deletedCount = userRepository.deleteExpiredPendingUsers(cutoff);
        if (deletedCount > 0) {
            log.info("Purged {} expired pending verification user account(s) created before {}", deletedCount, cutoff);
        }
    }
}
