package com.smartfinance.smartfinancedriveplatform.iam.infrastructure.authorization.sbc.pipeline;

import com.smartfinance.smartfinancedriveplatform.iam.infrastructure.authorization.sbc.services.UserDetailsServiceImpl;
import com.smartfinance.smartfinancedriveplatform.iam.infrastructure.tokens.jwt.JwtTokenService;
import com.smartfinance.smartfinancedriveplatform.iam.infrastructure.tokens.jwt.services.TokenBlacklistService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("JwtAuthenticationFilter Unit Tests")
class JwtAuthenticationFilterTest {

    private JwtTokenService jwtTokenService;

    @Mock
    private UserDetailsServiceImpl userDetailsService;

    @Mock
    private TokenBlacklistService tokenBlacklistService;

    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        jwtTokenService = new JwtTokenService();
        ReflectionTestUtils.setField(jwtTokenService, "secret", "SecretKeyForTestingJwtTokenServiceInSmartFinanceDrivePlatform2026!");
        ReflectionTestUtils.setField(jwtTokenService, "expirationMs", 3600000L);
        ReflectionTestUtils.setField(jwtTokenService, "refreshExpirationMs", 604800000L);
        ReflectionTestUtils.setField(jwtTokenService, "onboardingExpirationMs", 900000L);
        when(tokenBlacklistService.isBlacklisted(anyString())).thenReturn(false);
        filter = new JwtAuthenticationFilter(jwtTokenService, userDetailsService, tokenBlacklistService);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Should authenticate scoped onboarding token for RENIEC lookup endpoint")
    void shouldAuthenticateOnboardingTokenForReniecPath() throws Exception {
        String onboardingToken = jwtTokenService.generateOnboardingToken(101L, "user@example.com");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/profiles/reniec/dni/12345678");
        request.addHeader("Authorization", "Bearer " + onboardingToken);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertTrue(auth.isAuthenticated());
        assertEquals("user@example.com", auth.getPrincipal());
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> "ROLE_ONBOARDING".equals(a.getAuthority())));
    }

    @Test
    @DisplayName("Should authenticate scoped onboarding token for SUNAT RUC and corporate lookup endpoints")
    void shouldAuthenticateOnboardingTokenForRucLookupPaths() throws Exception {
        String onboardingToken = jwtTokenService.generateOnboardingToken(101L, "user@example.com");

        for (String path : new String[]{
                "/api/v1/partners/sunat/ruc/20100047218",
                "/api/v1/partners/corporate-verification/lookup/20100047218"
        }) {
            SecurityContextHolder.clearContext();
            MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
            request.addHeader("Authorization", "Bearer " + onboardingToken);
            filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            assertNotNull(auth, "Expected authentication for path: " + path);
            assertTrue(auth.isAuthenticated());
            assertTrue(auth.getAuthorities().stream().anyMatch(a -> "ROLE_ONBOARDING".equals(a.getAuthority())));
        }
    }

    @Test
    @DisplayName("Should reject scoped onboarding token on non-onboarding endpoints")
    void shouldNotAuthenticateOnboardingTokenForNonOnboardingPath() throws Exception {
        String onboardingToken = jwtTokenService.generateOnboardingToken(101L, "user@example.com");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/profiles/users/101");
        request.addHeader("Authorization", "Bearer " + onboardingToken);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
