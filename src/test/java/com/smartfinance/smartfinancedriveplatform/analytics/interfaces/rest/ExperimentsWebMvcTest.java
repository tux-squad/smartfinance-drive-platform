package com.smartfinance.smartfinancedriveplatform.analytics.interfaces.rest;

import com.smartfinance.smartfinancedriveplatform.analytics.application.commandservices.ExperimentCommandService;
import com.smartfinance.smartfinancedriveplatform.analytics.application.queryservices.ExperimentQueryService;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.aggregates.ExperimentAssignment;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.AnonymizedExperimentEventRow;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentCode;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentFunnelMetrics;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentVariant;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ParticipantId;
import com.smartfinance.smartfinancedriveplatform.iam.infrastructure.authorization.sbc.pipeline.JwtAuthenticationFilter;
import com.smartfinance.smartfinancedriveplatform.iam.infrastructure.authorization.sbc.pipeline.RateLimitingFilter;
import com.smartfinance.smartfinancedriveplatform.iam.infrastructure.tokens.jwt.JwtTokenService;
import com.smartfinance.smartfinancedriveplatform.shared.interfaces.rest.setup.GlobalExceptionHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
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

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {ExperimentsController.class, ExperimentAnalyticsController.class, GlobalExceptionHandler.class})
@Import(ExperimentsWebMvcTest.SecurityTestConfig.class)
@DisplayName("Experiments & ExperimentAnalytics WebMvc Security Tests")
class ExperimentsWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExperimentCommandService experimentCommandService;

    @MockitoBean
    private ExperimentQueryService experimentQueryService;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockitoBean
    private RateLimitingFilter rateLimitingFilter;

    @MockitoBean
    private JwtTokenService jwtTokenService;

    @MockitoBean
    private org.springframework.cache.CacheManager cacheManager;

    @org.junit.jupiter.api.BeforeEach
    void setUp() throws Exception {
        org.mockito.Mockito.doAnswer(invocation -> {
            jakarta.servlet.ServletRequest req = invocation.getArgument(0);
            jakarta.servlet.ServletResponse res = invocation.getArgument(1);
            jakarta.servlet.FilterChain chain = invocation.getArgument(2);
            chain.doFilter(req, res);
            return null;
        }).when(jwtAuthenticationFilter).doFilter(any(), any(), any());

        org.mockito.Mockito.doAnswer(invocation -> {
            jakarta.servlet.ServletRequest req = invocation.getArgument(0);
            jakarta.servlet.ServletResponse res = invocation.getArgument(1);
            jakarta.servlet.FilterChain chain = invocation.getArgument(2);
            chain.doFilter(req, res);
            return null;
        }).when(rateLimitingFilter).doFilter(any(), any(), any());
    }

    @TestConfiguration
    @EnableMethodSecurity
    static class SecurityTestConfig {
        @Bean
        SecurityFilterChain testSecurityFilterChain(HttpSecurity http) throws Exception {
            return http
                    .csrf(AbstractHttpConfigurer::disable)
                    .authorizeHttpRequests(auth -> auth
                            .requestMatchers("/api/v1/experiments/**").permitAll()
                            .anyRequest().authenticated()
                    )
                    .build();
        }
    }

    @Test
    @DisplayName("POST /api/v1/experiments/events should accept valid telemetry anonymously with 202")
    void ingestEventReturns202Accepted() throws Exception {
        UUID eventId = UUID.randomUUID();
        when(experimentCommandService.handle(any(com.smartfinance.smartfinancedriveplatform.analytics.domain.model.commands.IngestExperimentEventCommand.class)))
                .thenReturn(true);

        String payload = """
                {
                    "eventId": "%s",
                    "experimentCode": "EX01",
                    "variant": "VARIANT_A",
                    "participantId": "anon-12345",
                    "eventName": "simulation_saved",
                    "platform": "WEB"
                }
                """.formatted(eventId);

        mockMvc.perform(post("/api/v1/experiments/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("accepted"))
                .andExpect(jsonPath("$.eventId").value(eventId.toString()));
    }

    @Test
    @DisplayName("POST /api/v1/experiments/assignments should return sticky variant assignment")
    void assignVariantReturns200() throws Exception {
        ExperimentAssignment assignment = new ExperimentAssignment(
                UUID.randomUUID(),
                new ParticipantId("anon-12345"),
                new ExperimentCode("EX01"),
                ExperimentVariant.CONTROL,
                Instant.now()
        );
        when(experimentCommandService.handle(any(com.smartfinance.smartfinancedriveplatform.analytics.domain.model.commands.AssignExperimentVariantCommand.class)))
                .thenReturn(assignment);

        String payload = """
                {
                    "participantId": "anon-12345",
                    "experimentCode": "EX01"
                }
                """;

        mockMvc.perform(post("/api/v1/experiments/assignments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.experimentCode").value("EX01"))
                .andExpect(jsonPath("$.variant").value("CONTROL"));
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("GET /api/v1/analytics/experiments/EX01/funnel should forbid non-admin users")
    void funnelForbiddenForUser() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/experiments/EX01/funnel"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /api/v1/analytics/experiments/EX01/export?format=csv should return CSV for ADMIN")
    void exportCsvAllowedForAdmin() throws Exception {
        when(experimentQueryService.handle(any(com.smartfinance.smartfinancedriveplatform.analytics.domain.model.queries.ExportExperimentEventsQuery.class))).thenReturn(List.of(
                new AnonymizedExperimentEventRow(
                        UUID.randomUUID(), "EX01", "VARIANT_A", "a1b2c3d4e5f60708",
                        "simulation_saved", "WEB", "{}", Instant.now()
                )
        ));

        mockMvc.perform(get("/api/v1/analytics/experiments/EX01/export?format=csv"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /api/v1/analytics/experiments/EX01/funnel should return funnel metrics for ADMIN")
    void funnelAllowedForAdmin() throws Exception {
        when(experimentQueryService.handle(any(com.smartfinance.smartfinancedriveplatform.analytics.domain.model.queries.GetExperimentFunnelQuery.class)))
                .thenReturn(new ExperimentFunnelMetrics("EX01", 10, 5, Map.of("CONTROL", Map.of("simulation_saved", 10L))));

        mockMvc.perform(get("/api/v1/analytics/experiments/EX01/funnel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.experimentCode").value("EX01"))
                .andExpect(jsonPath("$.totalEvents").value(10));
    }
}
