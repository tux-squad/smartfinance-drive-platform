package com.smartfinance.smartfinancedriveplatform.crm.infrastructure.scheduling;

import com.smartfinance.smartfinancedriveplatform.crm.domain.model.aggregates.TestDrive;
import com.smartfinance.smartfinancedriveplatform.crm.domain.repositories.TestDriveRepository;
import com.smartfinance.smartfinancedriveplatform.iam.application.outboundservices.EmailSenderService;
import com.smartfinance.smartfinancedriveplatform.iam.domain.repositories.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Scheduled job that dispatches email reminders for upcoming test drives with buyer consent (US-40).
 */
@Component
public class TestDriveReminderScheduler {

    private static final Logger log = LoggerFactory.getLogger(TestDriveReminderScheduler.class);

    private final TestDriveRepository testDriveRepository;
    private final UserRepository userRepository;
    private final EmailSenderService emailSenderService;

    public TestDriveReminderScheduler(
            TestDriveRepository testDriveRepository,
            UserRepository userRepository,
            EmailSenderService emailSenderService) {
        this.testDriveRepository = testDriveRepository;
        this.userRepository = userRepository;
        this.emailSenderService = emailSenderService;
    }

    @Scheduled(fixedDelayString = "${app.crm.reminder-interval-ms:900000}")
    @Transactional
    public void sendUpcomingReminders() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime windowEnd = now.plusHours(24);
        List<TestDrive> dueReminders = testDriveRepository.findPendingReminders(now, windowEnd);

        for (TestDrive testDrive : dueReminders) {
            try {
                Long userId = Long.parseLong(testDrive.getBuyerUserId());
                userRepository.findById(userId).ifPresent(user -> {
                    String email = user.getUsername().username();
                    String subject = "SmartFinance Drive - Test Drive Reminder";
                    String body = "<p>Reminder: you have a test drive scheduled for <strong>"
                            + testDrive.getScheduledDateTime() + "</strong>.</p>";
                    emailSenderService.sendNotificationEmail(email, subject, body);
                    testDrive.markReminderSent();
                    testDriveRepository.save(testDrive);
                });
            } catch (Exception ex) {
                log.error("Failed to dispatch test-drive reminder for [{}]: {}", testDrive.getId().value(), ex.getMessage());
            }
        }
    }
}
