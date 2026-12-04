package com.smartfinance.smartfinancedriveplatform.scoring.interfaces.rest;

import com.smartfinance.smartfinancedriveplatform.financing.domain.model.valueobjects.InstallmentEstimate;
import com.smartfinance.smartfinancedriveplatform.financing.domain.services.InstallmentEstimator;
import com.smartfinance.smartfinancedriveplatform.financing.interfaces.rest.SimulationEstimatorController;
import com.smartfinance.smartfinancedriveplatform.iam.infrastructure.authorization.sbc.pipeline.JwtAuthenticationFilter;
import com.smartfinance.smartfinancedriveplatform.iam.infrastructure.authorization.sbc.pipeline.RateLimitingFilter;
import com.smartfinance.smartfinancedriveplatform.iam.infrastructure.tokens.jwt.JwtTokenService;
import com.smartfinance.smartfinancedriveplatform.profiles.application.queryservices.ProfileQueryService;
import com.smartfinance.smartfinancedriveplatform.profiles.domain.model.aggregates.Profile;
import com.smartfinance.smartfinancedriveplatform.profiles.domain.model.queries.GetProfileByUserIdQuery;
import com.smartfinance.smartfinancedriveplatform.profiles.domain.model.valueobjects.UserId;
import com.smartfinance.smartfinancedriveplatform.scoring.domain.services.PreEvaluationCalculator;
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
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {PreEvaluationController.class, SimulationEstimatorController.class, GlobalExceptionHandler.class})
@Import({PreEvaluationAndEstimatorWebMvcTest.SecurityTestConfig.class, PreEvaluationCalculator.class, InstallmentEstimator.class})
@DisplayName("PreEvaluation & SimulationEstimator WebMvc Tests")
class PreEvaluationAndEstimatorWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProfileQueryService profileQueryService;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockitoBean
    private RateLimitingFilter rateLimitingFilter;

    @MockitoBean
    private JwtTokenService jwtTokenService;

    @MockitoBean
    private CacheManager cacheManager;

    @TestConfiguration
    @EnableMethodSecurity
    static class SecurityTestConfig {
        @Bean
        SecurityFilterChain testSecurityFilterChain(HttpSecurity http) throws Exception {
            return http
                    .csrf(AbstractHttpConfigurer::disable)
                    .authorizeHttpRequests(auth -> auth
                            .requestMatchers("/api/v1/simulations/estimate").permitAll()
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
    @DisplayName("POST /api/v1/simulations/estimate should work publicly without authentication")
    void estimateWorksAnonymously() throws Exception {
        String payload = """
                {
                    "vehiclePriceAmount": 80000.00,
                    "currency": "PEN",
                    "downPaymentPercentage": 20.00,
                    "loanTermMonths": 48,
                    "annualEffectiveRate": 12.00
                }
                """;

        mockMvc.perform(post("/api/v1/simulations/estimate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.financedAmount").value(64000.00))
                .andExpect(jsonPath("$.downPaymentAmount").value(16000.00));
    }

    @Test
    @WithMockUser(username = "101", roles = "USER")
    @DisplayName("GET /api/v1/credit-scores/pre-evaluate should preload DNI and income from Profile")
    void preEvaluatePreloadsFromProfile() throws Exception {
        Profile profile = new Profile(
                new UserId("101"),
                "buyer@smartfinance.pe",
                "12345678",
                "JUAN PEREZ",
                LocalDate.of(1995, 1, 1),
                "+51",
                "987654321",
                new Money(new BigDecimal("6000.00"), "PEN"),
                "EMPLOYED"
        );
        when(profileQueryService.handle(any(GetProfileByUserIdQuery.class))).thenReturn(Optional.of(profile));

        mockMvc.perform(get("/api/v1/credit-scores/pre-evaluate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preloadedFromProfile").value(true))
                .andExpect(jsonPath("$.nationalId").value("12345678"))
                .andExpect(jsonPath("$.monthlyIncome").value(6000.00))
                .andExpect(jsonPath("$.recommendedInstallment").value(1800.00));
    }
}
