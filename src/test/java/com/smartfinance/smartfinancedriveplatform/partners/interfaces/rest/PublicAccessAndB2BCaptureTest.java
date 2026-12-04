package com.smartfinance.smartfinancedriveplatform.partners.interfaces.rest;

import com.smartfinance.smartfinancedriveplatform.billing.application.internal.commandservices.PlanCommandService;
import com.smartfinance.smartfinancedriveplatform.billing.application.internal.queryservices.PlanQueryService;
import com.smartfinance.smartfinancedriveplatform.billing.domain.model.aggregates.Plan;
import com.smartfinance.smartfinancedriveplatform.billing.domain.model.queries.GetAllActivePlansQuery;
import com.smartfinance.smartfinancedriveplatform.billing.domain.model.valueobjects.BillingCycle;
import com.smartfinance.smartfinancedriveplatform.billing.interfaces.rest.PlansController;
import com.smartfinance.smartfinancedriveplatform.catalog.application.queryservices.VehicleQueryService;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.aggregates.Vehicle;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.queries.GetVehicleByIdQuery;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.valueobjects.FinancialEntityId;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.valueobjects.UserId;
import com.smartfinance.smartfinancedriveplatform.catalog.domain.model.valueobjects.VehicleId;
import com.smartfinance.smartfinancedriveplatform.iam.infrastructure.authorization.sbc.pipeline.JwtAuthenticationFilter;
import com.smartfinance.smartfinancedriveplatform.iam.infrastructure.authorization.sbc.pipeline.RateLimitingFilter;
import com.smartfinance.smartfinancedriveplatform.iam.infrastructure.tokens.jwt.JwtTokenService;
import com.smartfinance.smartfinancedriveplatform.partners.domain.model.aggregates.DemoRequest;
import com.smartfinance.smartfinancedriveplatform.partners.domain.repositories.DemoRequestRepository;
import com.smartfinance.smartfinancedriveplatform.projections.application.queryservices.DepreciationProjectionQueryService;
import com.smartfinance.smartfinancedriveplatform.projections.domain.model.queries.GetDepreciationProjectionsByVehicleIdQuery;
import com.smartfinance.smartfinancedriveplatform.projections.interfaces.rest.PublicDepreciationController;
import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;
import com.smartfinance.smartfinancedriveplatform.shared.domain.model.valueobjects.Money;
import com.smartfinance.smartfinancedriveplatform.shared.interfaces.rest.setup.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        PlansController.class,
        DemoRequestsController.class,
        PublicDepreciationController.class,
        GlobalExceptionHandler.class
})
@Import(PublicAccessAndB2BCaptureTest.SecurityTestConfig.class)
@DisplayName("Public Access (Plans, Depreciation) & B2B Demo Requests WebMvc Tests")
class PublicAccessAndB2BCaptureTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean private PlanCommandService planCommandService;
    @MockitoBean private PlanQueryService planQueryService;
    @MockitoBean private DemoRequestRepository demoRequestRepository;
    @MockitoBean private DepreciationProjectionQueryService projectionQueryService;
    @MockitoBean private VehicleQueryService vehicleQueryService;
    @MockitoBean private JwtAuthenticationFilter jwtAuthenticationFilter;
    @MockitoBean private RateLimitingFilter rateLimitingFilter;
    @MockitoBean private JwtTokenService jwtTokenService;
    @MockitoBean private CacheManager cacheManager;

    @TestConfiguration
    @EnableMethodSecurity
    static class SecurityTestConfig {
        @Bean
        SecurityFilterChain testSecurityFilterChain(HttpSecurity http) throws Exception {
            return http
                    .csrf(AbstractHttpConfigurer::disable)
                    .authorizeHttpRequests(auth -> auth
                            .requestMatchers(HttpMethod.GET, "/api/v1/billing/plans/**", "/api/v1/depreciation-projections/public/**").permitAll()
                            .requestMatchers(HttpMethod.POST, "/api/v1/partners/demo-requests").permitAll()
                            .anyRequest().authenticated()
                    )
                    .build();
        }
    }

    @BeforeEach
    void setUp() throws Exception {
        doAnswer(invocation -> {
            jakarta.servlet.ServletRequest req = invocation.getArgument(0);
            jakarta.servlet.ServletResponse res = invocation.getArgument(1);
            jakarta.servlet.FilterChain chain = invocation.getArgument(2);
            chain.doFilter(req, res);
            return null;
        }).when(jwtAuthenticationFilter).doFilter(any(), any(), any());

        doAnswer(invocation -> {
            jakarta.servlet.ServletRequest req = invocation.getArgument(0);
            jakarta.servlet.ServletResponse res = invocation.getArgument(1);
            jakarta.servlet.FilterChain chain = invocation.getArgument(2);
            chain.doFilter(req, res);
            return null;
        }).when(rateLimitingFilter).doFilter(any(), any(), any());
    }

    @Test
    @DisplayName("GET /api/v1/billing/plans should be publicly accessible and return pilot terms")
    void publicPlansExposePilotTerms() throws Exception {
        Plan plan = new Plan("Dealer Pro", "Full dealer suite", new BigDecimal("99.00"), "USD", BillingCycle.MONTHLY, 50, 500, "price_123");
        when(planQueryService.handle(any(GetAllActivePlansQuery.class))).thenReturn(List.of(plan));

        mockMvc.perform(get("/api/v1/billing/plans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Dealer Pro"))
                .andExpect(jsonPath("$[0].pilotDays").value(30))
                .andExpect(jsonPath("$[0].benefits").isArray());
    }

    @Test
    @DisplayName("POST /api/v1/partners/demo-requests should create request publicly without commitment")
    void publicDemoRequestReturns201() throws Exception {
        when(demoRequestRepository.save(any(DemoRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        String payload = """
                {
                    "contactName": "Carlos Mendoza",
                    "dealershipName": "Autos Lima SAC",
                    "dealershipType": "MULTIBRAND",
                    "email": "carlos@autoslima.pe"
                }
                """;

        mockMvc.perform(post("/api/v1/partners/demo-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.noCommitment").value(true));
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("GET /api/v1/partners/demo-requests should forbid non-admin callers")
    void listDemoRequestsForbiddenForNonAdmin() throws Exception {
        mockMvc.perform(get("/api/v1/partners/demo-requests"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/depreciation-projections/public/vehicle/{id} should return 3-year summary publicly")
    void publicDepreciationReturnsSummary() throws Exception {
        UUID vehicleUuid = UUID.randomUUID();
        Vehicle vehicle = new Vehicle(
                new VehicleId(vehicleUuid),
                new UserId("dealer-1"),
                new FinancialEntityId(UUID.randomUUID()),
                "Toyota",
                "Corolla",
                2024,
                "NEW",
                new Money(new BigDecimal("100000.00"), "PEN"),
                null,
                "ACTIVE",
                0,
                "CVT",
                "1.8L",
                "FWD",
                List.of()
        );
        when(projectionQueryService.handle(any(GetDepreciationProjectionsByVehicleIdQuery.class))).thenReturn(List.of());
        when(vehicleQueryService.handle(any(GetVehicleByIdQuery.class))).thenReturn(Optional.of(vehicle));

        mockMvc.perform(get("/api/v1/depreciation-projections/public/vehicle/" + vehicleUuid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.projectedValue3YearsAmount").value(61412.50));
    }

    @Test
    @DisplayName("DemoRequest should reject invalid dealership type")
    void demoRequestValidatesDealershipType() {
        assertThrows(DomainValidationException.class, () -> new DemoRequest(
                null, "Carlos", "Autos SAC", "INVALID_TYPE", "carlos@autos.pe", null, null, null, null, null
        ));
    }
}
