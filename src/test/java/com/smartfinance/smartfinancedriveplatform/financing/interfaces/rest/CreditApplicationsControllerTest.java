package com.smartfinance.smartfinancedriveplatform.financing.interfaces.rest;

import com.smartfinance.smartfinancedriveplatform.financing.application.commandservices.CreditApplicationCommandService;
import com.smartfinance.smartfinancedriveplatform.financing.application.queryservices.CreditApplicationQueryService;
import com.smartfinance.smartfinancedriveplatform.financing.domain.model.aggregates.CreditApplication;
import com.smartfinance.smartfinancedriveplatform.financing.domain.model.queries.GetCreditApplicationByIdQuery;
import com.smartfinance.smartfinancedriveplatform.financing.domain.model.valueobjects.CreditApplicationId;
import com.smartfinance.smartfinancedriveplatform.profiles.domain.model.aggregates.Profile;
import com.smartfinance.smartfinancedriveplatform.profiles.domain.model.valueobjects.ProfileId;
import com.smartfinance.smartfinancedriveplatform.profiles.domain.model.valueobjects.UserId;
import com.smartfinance.smartfinancedriveplatform.profiles.domain.repositories.ProfileRepository;
import com.smartfinance.smartfinancedriveplatform.shared.domain.model.valueobjects.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("CreditApplicationsController Unit Tests")
class CreditApplicationsControllerTest {

    @Mock
    private CreditApplicationCommandService commandService;

    @Mock
    private CreditApplicationQueryService queryService;

    @Mock
    private ProfileRepository profileRepository;

    @Test
    @DisplayName("Should include applicantName from Profile when retrieving credit application")
    void shouldIncludeApplicantNameWhenProfileExists() {
        var controller = new CreditApplicationsController(commandService, queryService, profileRepository);
        UUID appId = UUID.randomUUID();
        CreditApplication app = new CreditApplication(
                new CreditApplicationId(appId),
                "3",
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                new Money(new BigDecimal("27120.00"), "USD"),
                new Money(new BigDecimal("6780.00"), "USD"),
                36,
                new Money(new BigDecimal("3500.00"), "USD"),
                "EMPLOYED",
                "PENDING",
                null,
                false
        );
        Profile profile = new Profile(
                new ProfileId(UUID.randomUUID()),
                new UserId("3"),
                "buyer@example.com",
                "46027897",
                "JUAN PEREZ GOMEZ",
                LocalDate.of(1995, 5, 10),
                "+51",
                "987654321",
                new Money(new BigDecimal("3500.00"), "USD"),
                "EMPLOYED"
        );

        when(queryService.handle(any(GetCreditApplicationByIdQuery.class))).thenReturn(Optional.of(app));
        when(profileRepository.findByUserId(new UserId("3"))).thenReturn(Optional.of(profile));

        var response = controller.getCreditApplicationById(appId);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("3", response.getBody().applicantUserId());
        assertEquals("JUAN PEREZ GOMEZ", response.getBody().applicantName());
    }
}
