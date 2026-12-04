package com.smartfinance.smartfinancedriveplatform.crm.application.internal.commandservices;

import com.smartfinance.smartfinancedriveplatform.analytics.application.internal.queryservices.DealerVehicleInsightsService;
import com.smartfinance.smartfinancedriveplatform.analytics.infrastructure.scheduling.WeeklyDealerDigestScheduler;
import com.smartfinance.smartfinancedriveplatform.catalog.application.internal.commandservices.VehicleCommandServiceImpl;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.aggregates.Vehicle;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.aggregates.VehicleActionLog;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.commands.UpdateVehicleStatusCommand;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.valueobjects.FinancialEntityId;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.valueobjects.UserId;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.valueobjects.VehicleId;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.repositories.VehicleActionLogRepository;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.repositories.VehicleRepository;
import com.smartfinance.smartfinancedriveplatform.crm.domain.model.aggregates.TestDrive;
import com.smartfinance.smartfinancedriveplatform.crm.domain.model.commands.ScheduleTestDriveCommand;
import com.smartfinance.smartfinancedriveplatform.crm.domain.model.valueobjects.TestDriveId;
import com.smartfinance.smartfinancedriveplatform.crm.domain.repositories.ProspectRepository;
import com.smartfinance.smartfinancedriveplatform.crm.domain.repositories.TestDriveRepository;
import com.smartfinance.smartfinancedriveplatform.crm.infrastructure.scheduling.TestDriveReminderScheduler;
import com.smartfinance.smartfinancedriveplatform.financing.domain.repositories.CreditApplicationRepository;
import com.smartfinance.smartfinancedriveplatform.financing.domain.repositories.SimulationRepository;
import com.smartfinance.smartfinancedriveplatform.iam.application.outboundservices.EmailSenderService;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.aggregates.User;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.Password;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.Roles;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.Username;
import com.smartfinance.smartfinancedriveplatform.iam.domain.repositories.UserRepository;
import com.smartfinance.smartfinancedriveplatform.partners.domain.model.aggregates.Dealership;
import com.smartfinance.smartfinancedriveplatform.partners.domain.model.valueobjects.DealershipId;
import com.smartfinance.smartfinancedriveplatform.partners.domain.repositories.DealershipRepository;
import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;
import com.smartfinance.smartfinancedriveplatform.shared.domain.model.valueobjects.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CRM Automation, Vehicle Action Logs & Dealer Insights Unit Tests")
class CrmAutomationAndDealerInsightsTest {

    @Mock private ProspectRepository prospectRepository;
    @Mock private TestDriveRepository testDriveRepository;
    @Mock private UserRepository userRepository;
    @Mock private EmailSenderService emailSenderService;
    @Mock private VehicleRepository vehicleRepository;
    @Mock private VehicleActionLogRepository actionLogRepository;
    @Mock private ObjectProvider<VehicleActionLogRepository> actionLogRepositoryProvider;
    @Mock private SimulationRepository simulationRepository;
    @Mock private CreditApplicationRepository creditApplicationRepository;
    @Mock private DealershipRepository dealershipRepository;

    @Test
    @DisplayName("ScheduleTestDrive should reject conflicting time slot at the same dealership")
    void scheduleTestDriveRejectsConflictingSlot() {
        UUID dealershipId = UUID.randomUUID();
        LocalDateTime slot = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0);
        TestDrive existing = new TestDrive(
                new TestDriveId(UUID.randomUUID()), "1", UUID.randomUUID(), dealershipId,
                slot, "SCHEDULED", null
        );
        when(testDriveRepository.findAllByDealershipId(dealershipId)).thenReturn(List.of(existing));

        CrmCommandServiceImpl service = new CrmCommandServiceImpl(prospectRepository, testDriveRepository);
        DomainValidationException ex = assertThrows(DomainValidationException.class,
                () -> service.handle(new ScheduleTestDriveCommand(
                        "2", UUID.randomUUID(), dealershipId, slot.plusMinutes(15), "Test", false, true
                )));

        assertEquals("crm.error.testDrive.slotUnavailable", ex.getMessage());
        verify(testDriveRepository, never()).save(any());
    }

    @Test
    @DisplayName("TestDriveReminderScheduler should dispatch email and mark reminderSent")
    void reminderSchedulerDispatchesEmail() {
        TestDrive td = new TestDrive(
                new TestDriveId(UUID.randomUUID()), "10", UUID.randomUUID(), UUID.randomUUID(),
                LocalDateTime.now().plusHours(4), "SCHEDULED", null
        ).withAutomationFlags(false, true, false);
        User buyer = new User(10L, new Username("buyer@smartfinance.pe"), new Password("hashedPassword123!"), List.of(Roles.ROLE_USER));

        when(testDriveRepository.findPendingReminders(any(), any())).thenReturn(List.of(td));
        when(userRepository.findById(10L)).thenReturn(Optional.of(buyer));

        TestDriveReminderScheduler scheduler = new TestDriveReminderScheduler(testDriveRepository, userRepository, emailSenderService);
        scheduler.sendUpcomingReminders();

        verify(emailSenderService).sendNotificationEmail(eq("buyer@smartfinance.pe"), any(), contains("test drive"));
        assertTrue(td.isReminderSent());
        verify(testDriveRepository).save(td);
    }

    @Test
    @DisplayName("UpdateVehicleStatus to SOLD should log action with computed daysOnLot")
    void markVehicleSoldLogsDaysOnLot() {
        UUID vehicleUuid = UUID.randomUUID();
        Vehicle vehicle = new Vehicle(
                new VehicleId(vehicleUuid),
                new UserId("dealer-1"),
                new FinancialEntityId(UUID.randomUUID()),
                "Kia", "Sportage", 2024, "NEW",
                new Money(new BigDecimal("110000.00"), "PEN"),
                null, "ACTIVE", 0, "AT", "2.0L", "AWD", List.of()
        ).withCreatedAt(Instant.now().minus(12, ChronoUnit.DAYS));

        when(actionLogRepositoryProvider.getIfAvailable()).thenReturn(actionLogRepository);
        when(vehicleRepository.findById(new VehicleId(vehicleUuid))).thenReturn(Optional.of(vehicle));
        when(vehicleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        VehicleCommandServiceImpl service = new VehicleCommandServiceImpl(vehicleRepository, actionLogRepositoryProvider);
        service.handle(new UpdateVehicleStatusCommand(new VehicleId(vehicleUuid), "SOLD"));

        ArgumentCaptor<VehicleActionLog> captor = ArgumentCaptor.forClass(VehicleActionLog.class);
        verify(actionLogRepository).save(captor.capture());
        assertEquals("STATUS_UPDATED", captor.getValue().getActionType());
        assertEquals("SOLD", captor.getValue().getNewValue());
        assertNotNull(captor.getValue().getDaysOnLot());
        assertTrue(captor.getValue().getDaysOnLot() >= 11);
    }

    @Test
    @DisplayName("DealerVehicleInsightsService and WeeklyDealerDigestScheduler should aggregate and email metrics")
    void dealerInsightsAndWeeklyDigestWork() {
        UUID vehicleUuid = UUID.randomUUID();
        Vehicle vehicle = new Vehicle(
                new VehicleId(vehicleUuid),
                new UserId("dealer-1"),
                new FinancialEntityId(UUID.randomUUID()),
                "Hyundai", "Tucson", 2024, "NEW",
                new Money(new BigDecimal("105000.00"), "PEN"),
                null, "ACTIVE", 0, "AT", "2.0L", "FWD", List.of()
        );
        Dealership dealership = new Dealership(
                new DealershipId(UUID.randomUUID()), "dealer-1", "20123456789",
                "Dealer Norte", "Av. Lima 123", "999888777", "dealer@norte.pe",
                null, null, null, 4.8, null, null, true
        );

        when(vehicleRepository.findAllByUserId(new UserId("dealer-1"))).thenReturn(List.of(vehicle));
        when(simulationRepository.findAll()).thenReturn(List.of());
        when(prospectRepository.findAllByDealerUserId("dealer-1")).thenReturn(List.of());
        when(creditApplicationRepository.findAllByVehicleIdIn(List.of(vehicleUuid))).thenReturn(List.of());
        when(dealershipRepository.findByUserId("dealer-1")).thenReturn(Optional.of(dealership));
        when(testDriveRepository.findAllByDealershipId(dealership.getId().value())).thenReturn(List.of());
        when(dealershipRepository.findAll(eq(null), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(dealership)));

        DealerVehicleInsightsService insightsService = new DealerVehicleInsightsService(
                vehicleRepository, simulationRepository, prospectRepository,
                testDriveRepository, creditApplicationRepository, dealershipRepository
        );
        WeeklyDealerDigestScheduler digestScheduler = new WeeklyDealerDigestScheduler(
                dealershipRepository, insightsService, emailSenderService
        );

        digestScheduler.sendWeeklyDigests();

        verify(emailSenderService).sendNotificationEmail(eq("dealer@norte.pe"), any(), contains("Hyundai Tucson"));
    }
}
