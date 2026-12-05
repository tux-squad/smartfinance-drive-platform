package com.smartfinance.smartfinancedriveplatform.iam.application.internal.commandservices;

import com.smartfinance.smartfinancedriveplatform.iam.application.outboundservices.EmailSenderService;
import com.smartfinance.smartfinancedriveplatform.iam.application.outboundservices.OtpGeneratorService;
import com.smartfinance.smartfinancedriveplatform.iam.application.outboundservices.tokens.GoogleTokenVerifierService;
import com.smartfinance.smartfinancedriveplatform.iam.application.outboundservices.tokens.TokenService;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.aggregates.EmailVerificationSession;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.aggregates.User;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.commands.CompleteOnboardingRegistrationCommand;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.AccountStatus;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.EmailVerificationStatus;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.OnboardingAccountType;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.Roles;
import com.smartfinance.smartfinancedriveplatform.iam.domain.repositories.CorporateVerificationSessionRepository;
import com.smartfinance.smartfinancedriveplatform.iam.domain.repositories.EmailVerificationSessionRepository;
import com.smartfinance.smartfinancedriveplatform.iam.domain.repositories.UserRepository;
import com.smartfinance.smartfinancedriveplatform.iam.domain.services.HashingService;
import com.smartfinance.smartfinancedriveplatform.iam.infrastructure.tokens.jwt.services.TokenBlacklistService;
import com.smartfinance.smartfinancedriveplatform.partners.application.commandservices.DealershipCommandService;
import com.smartfinance.smartfinancedriveplatform.partners.application.commandservices.FinancialEntityCommandService;
import com.smartfinance.smartfinancedriveplatform.partners.application.outboundservices.SunatRucVerifierService;
import com.smartfinance.smartfinancedriveplatform.partners.domain.model.valueobjects.SunatRucInfo;
import com.smartfinance.smartfinancedriveplatform.partners.domain.repositories.DealershipRepository;
import com.smartfinance.smartfinancedriveplatform.partners.domain.repositories.FinancialEntityRepository;
import com.smartfinance.smartfinancedriveplatform.partners.domain.services.CorporateDomainCatalog;
import com.smartfinance.smartfinancedriveplatform.profiles.application.commandservices.ProfileCommandService;
import com.smartfinance.smartfinancedriveplatform.profiles.application.outboundservices.ReniecDniVerifierService;
import com.smartfinance.smartfinancedriveplatform.profiles.domain.model.valueobjects.ReniecDniInfo;
import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Atomic All-or-Nothing Onboarding Registration Tests")
class CompleteOnboardingRegistrationTest {

    @Mock private UserRepository userRepository;
    @Mock private HashingService hashingService;
    @Mock private TokenService tokenService;
    @Mock private GoogleTokenVerifierService googleTokenVerifierService;
    @Mock private TokenBlacklistService tokenBlacklistService;
    @Mock private SunatRucVerifierService sunatRucVerifierService;
    @Mock private FinancialEntityCommandService financialEntityCommandService;
    @Mock private DealershipCommandService dealershipCommandService;
    @Mock private CorporateVerificationSessionRepository corporateVerificationSessionRepository;
    @Mock private OtpGeneratorService otpGeneratorService;
    @Mock private EmailSenderService emailSenderService;
    @Mock private FinancialEntityRepository financialEntityRepository;
    @Mock private DealershipRepository dealershipRepository;
    @Mock private ReniecDniVerifierService reniecDniVerifierService;
    @Mock private ProfileCommandService profileCommandService;
    @Mock private EmailVerificationSessionRepository emailVerificationSessionRepository;

    private CorporateDomainCatalog corporateDomainCatalog;
    private UserCommandServiceImpl userCommandService;

    @BeforeEach
    void setUp() {
        corporateDomainCatalog = new CorporateDomainCatalog();
        userCommandService = new UserCommandServiceImpl(
                userRepository, hashingService, tokenService, googleTokenVerifierService,
                tokenBlacklistService, sunatRucVerifierService, financialEntityCommandService,
                dealershipCommandService, corporateDomainCatalog, corporateVerificationSessionRepository,
                otpGeneratorService, emailSenderService, financialEntityRepository, dealershipRepository,
                reniecDniVerifierService, profileCommandService, emailVerificationSessionRepository
        );
    }

    private EmailVerificationSession verifiedSession(String email, String token) {
        return new EmailVerificationSession(
                UUID.randomUUID(), email, "hash", 0, EmailVerificationStatus.VERIFIED,
                token, Instant.now(), Instant.now().plusSeconds(600), Instant.now()
        );
    }

    @Test
    @DisplayName("Should atomically create ACTIVE buyer and profile when email and DNI are valid")
    void shouldCompleteBuyerRegistrationAtomically() {
        when(emailVerificationSessionRepository.findByVerificationToken("ver-tok-1"))
                .thenReturn(Optional.of(verifiedSession("buyer@example.com", "ver-tok-1")));
        when(userRepository.findByUsername(any())).thenReturn(Optional.empty());
        when(hashingService.encode("StrongPass123!")).thenReturn("$2a$12$HashedPasswordExampleWithUpperCaseAndDigits123");
        when(reniecDniVerifierService.verifyDni("12345678")).thenReturn(Optional.of(
                new ReniecDniInfo("12345678", "1", "JUAN", "PEREZ", "GOMEZ", "JUAN PEREZ GOMEZ",
                        null, null, null, null, null, null, null, List.of(), null, null, null, null)));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            return new User(10L, u.getUsername(), u.getPassword(), u.getRoles(), 0, false, null,
                    AccountStatus.ACTIVE, true, true, Instant.now());
        });
        when(tokenService.generateToken(eq(10L), eq("buyer@example.com"), any())).thenReturn("jwt-access");
        when(tokenService.generateRefreshToken("buyer@example.com")).thenReturn("jwt-refresh");

        var cmd = new CompleteOnboardingRegistrationCommand(
                OnboardingAccountType.BUYER, "buyer@example.com", "StrongPass123!", true, "ver-tok-1",
                "12345678", null, LocalDate.of(1995, 5, 10), "+51", "987654321",
                new BigDecimal("4500.00"), "PEN", "EMPLOYED",
                null, null, null
        );

        var result = userCommandService.handle(cmd).orElseThrow();
        assertEquals("jwt-access", result.token());
        assertEquals(AccountStatus.ACTIVE, result.user().getAccountStatus());
        assertTrue(result.user().getRoles().contains(Roles.ROLE_USER));
        verify(profileCommandService).handle(any(com.smartfinance.smartfinancedriveplatform.profiles.domain.model.commands.CreateProfileCommand.class));
    }

    @Test
    @DisplayName("Should never save User when buyer DNI verification fails")
    void shouldNotSaveUserWhenBuyerDniFails() {
        when(emailVerificationSessionRepository.findByVerificationToken("ver-tok-1"))
                .thenReturn(Optional.of(verifiedSession("buyer@example.com", "ver-tok-1")));
        when(userRepository.findByUsername(any())).thenReturn(Optional.empty());
        when(hashingService.encode("StrongPass123!")).thenReturn("$2a$12$HashedPasswordExampleWithUpperCaseAndDigits123");
        when(reniecDniVerifierService.verifyDni("99999999")).thenReturn(Optional.empty());

        var cmd = new CompleteOnboardingRegistrationCommand(
                OnboardingAccountType.BUYER, "buyer@example.com", "StrongPass123!", true, "ver-tok-1",
                "99999999", null, LocalDate.of(1995, 5, 10), "+51", "987654321",
                new BigDecimal("4500.00"), "PEN", "EMPLOYED",
                null, null, null
        );

        assertThrows(DomainValidationException.class, () -> userCommandService.handle(cmd));
        verify(userRepository, never()).save(any());
        verify(profileCommandService, never()).handle(any(com.smartfinance.smartfinancedriveplatform.profiles.domain.model.commands.CreateProfileCommand.class));
    }

    @Test
    @DisplayName("Should atomically create ACTIVE dealership user and link Dealership when RUC and domain are valid")
    void shouldCompleteDealershipRegistrationAtomically() {
        when(emailVerificationSessionRepository.findByVerificationToken("ver-tok-dealer"))
                .thenReturn(Optional.of(verifiedSession("ventas@autoland.com.pe", "ver-tok-dealer")));
        when(userRepository.findByUsername(any())).thenReturn(Optional.empty());
        when(hashingService.encode("StrongPass123!")).thenReturn("$2a$12$HashedPasswordExampleWithUpperCaseAndDigits123");
        when(sunatRucVerifierService.verifyRuc("20349887714")).thenReturn(Optional.of(
                new SunatRucInfo("20349887714", "AUTOLAND PERU S.A.", "ACTIVO", "HABIDO",
                        "SOCIEDAD ANONIMA", "150101", "AV. JAVIER PRADO 123", "4510")));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            return new User(20L, u.getUsername(), u.getPassword(), u.getRoles(), 0, false, null,
                    AccountStatus.ACTIVE, true, true, Instant.now());
        });
        when(tokenService.generateToken(eq(20L), eq("ventas@autoland.com.pe"), any())).thenReturn("dealer-jwt");
        when(tokenService.generateRefreshToken("ventas@autoland.com.pe")).thenReturn("dealer-refresh");

        var cmd = new CompleteOnboardingRegistrationCommand(
                OnboardingAccountType.DEALERSHIP, "ventas@autoland.com.pe", "StrongPass123!", true, "ver-tok-dealer",
                null, null, null, null, null, null, null, null,
                "20349887714", null, null
        );

        var result = userCommandService.handle(cmd).orElseThrow();
        assertEquals("dealer-jwt", result.token());
        assertTrue(result.user().getRoles().contains(Roles.ROLE_DEALER));
        verify(dealershipCommandService).handle(any(com.smartfinance.smartfinancedriveplatform.partners.domain.model.commands.LinkDealershipToUserCommand.class));
    }

    @Test
    @DisplayName("Should atomically create ACTIVE financial entity user and link FinancialEntity when RUC and domain are valid")
    void shouldCompleteFinancialEntityRegistrationAtomically() {
        when(emailVerificationSessionRepository.findByVerificationToken("ver-tok-bank"))
                .thenReturn(Optional.of(verifiedSession("creditos@viabcp.com", "ver-tok-bank")));
        when(userRepository.findByUsername(any())).thenReturn(Optional.empty());
        when(hashingService.encode("StrongPass123!")).thenReturn("$2a$12$HashedPasswordExampleWithUpperCaseAndDigits123");
        when(sunatRucVerifierService.verifyRuc("20100047218")).thenReturn(Optional.of(
                new SunatRucInfo("20100047218", "BANCO DE CREDITO DEL PERU", "ACTIVO", "HABIDO",
                        "SOCIEDAD ANONIMA", "150101", "CALLE CENTENARIO 156", "6419")));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            return new User(30L, u.getUsername(), u.getPassword(), u.getRoles(), 0, false, null,
                    AccountStatus.ACTIVE, true, true, Instant.now());
        });
        when(tokenService.generateToken(eq(30L), eq("creditos@viabcp.com"), any())).thenReturn("bank-jwt");
        when(tokenService.generateRefreshToken("creditos@viabcp.com")).thenReturn("bank-refresh");

        var cmd = new CompleteOnboardingRegistrationCommand(
                OnboardingAccountType.FINANCIAL_INSTITUTION, "creditos@viabcp.com", "StrongPass123!", true, "ver-tok-bank",
                null, null, null, null, null, null, null, null,
                "20100047218", null, null
        );

        var result = userCommandService.handle(cmd).orElseThrow();
        assertEquals("bank-jwt", result.token());
        assertTrue(result.user().getRoles().contains(Roles.ROLE_FINANCIAL_INSTITUTION));
        verify(financialEntityCommandService).handle(any(com.smartfinance.smartfinancedriveplatform.partners.domain.model.commands.LinkFinancialEntityToUserCommand.class));
    }

    @Test
    @DisplayName("Should allow verified personal email (e.g. gmail) for corporate dealership registration when RUC is valid")
    void shouldAllowPersonalEmailForDealershipRegistration() {
        when(emailVerificationSessionRepository.findByVerificationToken("ver-tok-personal"))
                .thenReturn(Optional.of(verifiedSession("aldospeedcuber@gmail.com", "ver-tok-personal")));
        when(userRepository.findByUsername(any())).thenReturn(Optional.empty());
        when(hashingService.encode("StrongPass123!")).thenReturn("$2a$12$HashedPasswordExampleWithUpperCaseAndDigits123");
        when(sunatRucVerifierService.verifyRuc("20100132592")).thenReturn(Optional.of(
                new SunatRucInfo("20100132592", "TOYOTA DEL PERU S A", "ACTIVO", "HABIDO",
                        "SOCIEDAD ANONIMA", "150101", "AV. SANTO TORIBIO 173", "4510")));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            return new User(40L, u.getUsername(), u.getPassword(), u.getRoles(), 0, false, null,
                    AccountStatus.ACTIVE, true, true, Instant.now());
        });
        when(tokenService.generateToken(eq(40L), eq("aldospeedcuber@gmail.com"), any())).thenReturn("toyota-jwt");
        when(tokenService.generateRefreshToken("aldospeedcuber@gmail.com")).thenReturn("toyota-refresh");

        var cmd = new CompleteOnboardingRegistrationCommand(
                OnboardingAccountType.DEALERSHIP, "aldospeedcuber@gmail.com", "StrongPass123!", true, "ver-tok-personal",
                null, null, null, null, null, null, null, null,
                "20100132592", null, null
        );

        var result = userCommandService.handle(cmd).orElseThrow();
        assertEquals("toyota-jwt", result.token());
        assertTrue(result.user().getRoles().contains(Roles.ROLE_DEALER));
        verify(dealershipCommandService).handle(any(com.smartfinance.smartfinancedriveplatform.partners.domain.model.commands.LinkDealershipToUserCommand.class));
    }
}
