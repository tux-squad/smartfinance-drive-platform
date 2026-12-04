package com.smartfinance.smartfinancedriveplatform.iam.application.internal.commandservices;

import com.smartfinance.smartfinancedriveplatform.iam.application.outboundservices.EmailSenderService;
import com.smartfinance.smartfinancedriveplatform.iam.application.outboundservices.EmailValidationService;
import com.smartfinance.smartfinancedriveplatform.iam.application.outboundservices.OtpGeneratorService;
import com.smartfinance.smartfinancedriveplatform.iam.application.outboundservices.tokens.GoogleTokenVerifierService;
import com.smartfinance.smartfinancedriveplatform.iam.application.outboundservices.tokens.TokenService;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.aggregates.EmailVerificationSession;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.aggregates.User;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.commands.SignInCommand;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.commands.SignUpCommand;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.commands.VerifyEmailCodeCommand;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.commands.VerifyOnboardingIdentityCommand;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.AccountStatus;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.Password;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.Roles;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.Username;
import com.smartfinance.smartfinancedriveplatform.iam.domain.repositories.CorporateVerificationSessionRepository;
import com.smartfinance.smartfinancedriveplatform.iam.domain.repositories.EmailVerificationSessionRepository;
import com.smartfinance.smartfinancedriveplatform.iam.domain.repositories.UserRepository;
import com.smartfinance.smartfinancedriveplatform.iam.domain.services.HashingService;
import com.smartfinance.smartfinancedriveplatform.iam.infrastructure.scheduling.PendingUserCleanupScheduler;
import com.smartfinance.smartfinancedriveplatform.iam.infrastructure.tokens.jwt.services.TokenBlacklistService;
import com.smartfinance.smartfinancedriveplatform.partners.application.commandservices.DealershipCommandService;
import com.smartfinance.smartfinancedriveplatform.partners.application.commandservices.FinancialEntityCommandService;
import com.smartfinance.smartfinancedriveplatform.partners.application.outboundservices.SunatRucVerifierService;
import com.smartfinance.smartfinancedriveplatform.partners.domain.repositories.DealershipRepository;
import com.smartfinance.smartfinancedriveplatform.partners.domain.repositories.FinancialEntityRepository;
import com.smartfinance.smartfinancedriveplatform.partners.domain.services.CorporateDomainCatalog;
import com.smartfinance.smartfinancedriveplatform.profiles.application.commandservices.ProfileCommandService;
import com.smartfinance.smartfinancedriveplatform.profiles.application.outboundservices.ReniecDniVerifierService;
import com.smartfinance.smartfinancedriveplatform.profiles.domain.model.aggregates.Profile;
import com.smartfinance.smartfinancedriveplatform.profiles.domain.model.commands.CreateProfileCommand;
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
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserOnboardingLifecycleTest {

    @Mock private UserRepository userRepository;
    @Mock private HashingService hashingService;
    @Mock private TokenService tokenService;
    @Mock private GoogleTokenVerifierService googleTokenVerifierService;
    @Mock private TokenBlacklistService tokenBlacklistService;
    @Mock private SunatRucVerifierService sunatRucVerifierService;
    @Mock private FinancialEntityCommandService financialEntityCommandService;
    @Mock private DealershipCommandService dealershipCommandService;
    @Mock private CorporateDomainCatalog corporateDomainCatalog;
    @Mock private CorporateVerificationSessionRepository corporateVerificationSessionRepository;
    @Mock private OtpGeneratorService otpGeneratorService;
    @Mock private EmailSenderService emailSenderService;
    @Mock private FinancialEntityRepository financialEntityRepository;
    @Mock private DealershipRepository dealershipRepository;
    @Mock private ReniecDniVerifierService reniecDniVerifierService;
    @Mock private ProfileCommandService profileCommandService;
    @Mock private EmailVerificationSessionRepository emailVerificationSessionRepository;
    @Mock private EmailValidationService emailValidationService;

    private UserCommandServiceImpl userCommandService;
    private EmailVerificationCommandServiceImpl emailVerificationCommandService;

    @BeforeEach
    void setUp() {
        userCommandService = new UserCommandServiceImpl(
                userRepository, hashingService, tokenService, googleTokenVerifierService,
                tokenBlacklistService, sunatRucVerifierService, financialEntityCommandService,
                dealershipCommandService, corporateDomainCatalog, corporateVerificationSessionRepository,
                otpGeneratorService, emailSenderService, financialEntityRepository, dealershipRepository,
                reniecDniVerifierService, profileCommandService
        );
        emailVerificationCommandService = new EmailVerificationCommandServiceImpl(
                emailVerificationSessionRepository, emailSenderService, otpGeneratorService,
                emailValidationService, userRepository
        );
    }

    @Test
    @DisplayName("SignUp should create user in PENDING_VERIFICATION state")
    void signUpCreatesPendingUser() {
        Username username = new Username("newuser@smartfinance.pe");
        when(userRepository.findByUsername(username)).thenReturn(Optional.empty());
        when(hashingService.encode("Password123!")).thenReturn("hashedPassword123!");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<User> result = userCommandService.handle(new SignUpCommand(username, new Password("Password123!"), List.of(Roles.ROLE_USER)));

        assertTrue(result.isPresent());
        assertEquals(AccountStatus.PENDING_VERIFICATION, result.get().getAccountStatus());
        assertFalse(result.get().isEmailVerified());
        assertFalse(result.get().isIdentityVerified());
    }

    @Test
    @DisplayName("SignUp should perform lazy cleanup when an expired pending user exists")
    void signUpReplacesExpiredPendingUser() {
        Username username = new Username("expired@smartfinance.pe");
        User expiredPending = new User(
                99L, username, new Password("oldHashedPassword123!"), List.of(Roles.ROLE_USER),
                0, false, null, AccountStatus.PENDING_VERIFICATION, false, false,
                Instant.now().minus(25, ChronoUnit.HOURS)
        );
        when(userRepository.findByUsername(username)).thenReturn(Optional.of(expiredPending));
        when(hashingService.encode("Password123!")).thenReturn("newHashedPassword123!");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<User> result = userCommandService.handle(new SignUpCommand(username, new Password("Password123!"), List.of(Roles.ROLE_USER)));

        assertTrue(result.isPresent());
        verify(userRepository).deleteById(99L);
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("SignIn should reject PENDING_VERIFICATION users")
    void signInRejectsPendingUser() {
        Username username = new Username("pending@smartfinance.pe");
        User pendingUser = User.registerPending(username, new Password("hashedPassword123!"), List.of(Roles.ROLE_USER));
        when(userRepository.findByUsername(username)).thenReturn(Optional.of(pendingUser));
        when(hashingService.matches("Password123!", "hashedPassword123!")).thenReturn(true);

        DomainValidationException ex = assertThrows(DomainValidationException.class,
                () -> userCommandService.handle(new SignInCommand(username, new Password("Password123!"))));

        assertEquals("iam.error.accountPendingVerification", ex.getMessage());
        verifyNoInteractions(tokenService);
    }

    @Test
    @DisplayName("VerifyEmailCode should mark existing pending user emailVerified = true")
    void verifyEmailMarksUserEmailVerified() {
        String email = "verify@smartfinance.pe";
        EmailVerificationSession session = new EmailVerificationSession(email, "hash");
        User pendingUser = User.registerPending(new Username(email), new Password("hashedPassword123!"), List.of(Roles.ROLE_USER));

        when(emailVerificationSessionRepository.findLatestActiveSession(email)).thenReturn(Optional.of(session));
        when(otpGeneratorService.verifyOtp("123456", "hash")).thenReturn(true);
        when(emailVerificationSessionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findByUsername(new Username(email))).thenReturn(Optional.of(pendingUser));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        emailVerificationCommandService.handle(new VerifyEmailCodeCommand(email, "123456"));

        assertTrue(pendingUser.isEmailVerified());
        assertEquals(AccountStatus.PENDING_VERIFICATION, pendingUser.getAccountStatus());
        verify(userRepository).save(pendingUser);
    }

    @Test
    @DisplayName("VerifyOnboardingIdentity should verify DNI with RENIEC, create Profile, and activate user")
    void verifyOnboardingIdentityActivatesUser() {
        String email = "ready@smartfinance.pe";
        User emailVerifiedUser = new User(
                10L, new Username(email), new Password("hashedPassword123!"), List.of(Roles.ROLE_USER),
                0, false, null, AccountStatus.PENDING_VERIFICATION, true, false, Instant.now()
        );
        ReniecDniInfo dniInfo = new ReniecDniInfo(
                "12345678", "1", "JUAN", "PEREZ", "GOMEZ", "PEREZ GOMEZ JUAN",
                "LIMA", "LIMA", "LIMA", null, null, null, null, List.of(), null, null, null, null
        );

        when(userRepository.findByUsername(new Username(email))).thenReturn(Optional.of(emailVerifiedUser));
        when(reniecDniVerifierService.verifyDni("12345678")).thenReturn(Optional.of(dniInfo));
        when(profileCommandService.handle(any(CreateProfileCommand.class))).thenReturn(Optional.of(mock(Profile.class)));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<User> result = userCommandService.handle(new VerifyOnboardingIdentityCommand(
                email, "12345678", null, LocalDate.of(1995, 5, 10),
                "+51", "987654321", new BigDecimal("4500.00"), "PEN", "EMPLOYED"
        ));

        assertTrue(result.isPresent());
        assertTrue(result.get().isActive());
        assertTrue(result.get().isIdentityVerified());
        verify(profileCommandService).handle(any(CreateProfileCommand.class));
        verify(userRepository).save(emailVerifiedUser);
    }

    @Test
    @DisplayName("VerifyOnboardingIdentity should fail when email is not yet verified")
    void verifyOnboardingIdentityFailsIfEmailNotVerified() {
        String email = "unverified@smartfinance.pe";
        User pendingUser = User.registerPending(new Username(email), new Password("hashedPassword123!"), List.of(Roles.ROLE_USER));
        when(userRepository.findByUsername(new Username(email))).thenReturn(Optional.of(pendingUser));

        DomainValidationException ex = assertThrows(DomainValidationException.class,
                () -> userCommandService.handle(new VerifyOnboardingIdentityCommand(
                        email, "12345678", "JUAN PEREZ", LocalDate.of(1995, 5, 10),
                        "+51", "987654321", new BigDecimal("4500.00"), "PEN", "EMPLOYED"
                )));

        assertEquals("iam.error.emailNotVerified", ex.getMessage());
        verifyNoInteractions(reniecDniVerifierService);
        verifyNoInteractions(profileCommandService);
    }

    @Test
    @DisplayName("PendingUserCleanupScheduler should purge expired pending users")
    void schedulerPurgesExpiredPendingUsers() {
        when(userRepository.deleteExpiredPendingUsers(any(Instant.class))).thenReturn(3);
        PendingUserCleanupScheduler scheduler = new PendingUserCleanupScheduler(userRepository, 24);

        scheduler.purgeExpiredPendingUsers();

        verify(userRepository).deleteExpiredPendingUsers(any(Instant.class));
    }
}
