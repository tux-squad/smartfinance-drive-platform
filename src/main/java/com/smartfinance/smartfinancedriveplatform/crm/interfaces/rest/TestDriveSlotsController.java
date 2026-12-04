package com.smartfinance.smartfinancedriveplatform.crm.interfaces.rest;

import com.smartfinance.smartfinancedriveplatform.crm.domain.repositories.TestDriveRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * REST controller for suggesting available dealership test-drive time slots (US-39).
 */
@RestController
@RequestMapping(value = "/api/v1/test-drives/suggested-slots", produces = MediaType.APPLICATION_JSON_VALUE)
public class TestDriveSlotsController {

    private final TestDriveRepository testDriveRepository;

    public TestDriveSlotsController(TestDriveRepository testDriveRepository) {
        this.testDriveRepository = testDriveRepository;
    }

    /**
     * GET /api/v1/test-drives/suggested-slots?dealershipId={uuid}&date={YYYY-MM-DD}
     * Returns available 1-hour test-drive slots between 09:00 and 18:00 for the given dealership and date.
     */
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<LocalDateTime>> getSuggestedSlots(
            @RequestParam UUID dealershipId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate targetDate = date != null ? date : LocalDate.now().plusDays(1);

        Set<LocalDateTime> occupiedSlots = testDriveRepository.findAllByDealershipId(dealershipId).stream()
                .filter(td -> !"CANCELLED".equalsIgnoreCase(td.getStatus()))
                .map(td -> td.getScheduledDateTime().truncatedTo(ChronoUnit.HOURS))
                .filter(dt -> dt.toLocalDate().equals(targetDate))
                .collect(Collectors.toSet());

        List<LocalDateTime> available = IntStream.rangeClosed(9, 17)
                .mapToObj(hour -> LocalDateTime.of(targetDate, LocalTime.of(hour, 0)))
                .filter(slot -> !occupiedSlots.contains(slot))
                .toList();

        return ResponseEntity.ok(available);
    }
}
