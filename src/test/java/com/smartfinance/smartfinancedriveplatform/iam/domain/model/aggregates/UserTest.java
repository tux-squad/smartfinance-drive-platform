package com.smartfinance.smartfinancedriveplatform.iam.domain.model.aggregates;

import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.AccountStatus;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.Password;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.Roles;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.Username;
import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("User Aggregate Root Unit Tests")
class UserTest {

    @Test
    @DisplayName("Should create user successfully with valid username and password")
    void shouldCreateUserSuccessfully() {
        Username username = new Username("john.doe@example.com");
        Password password = new Password("SecretPassword123!");

        User user = new User(username, password);

        assertNotNull(user);
        assertEquals("john.doe@example.com", user.getUsername().username());
        assertEquals("SecretPassword123!", user.getPassword().password());
        assertEquals(1, user.getRoles().size());
        assertTrue(user.getRoles().contains(Roles.ROLE_USER));
    }

    @Test
    @DisplayName("Should throw exception when username format is invalid")
    void shouldThrowExceptionWhenUsernameInvalid() {
        assertThrows(DomainValidationException.class, () -> new Username("invalid-email-string"));
        assertThrows(DomainValidationException.class, () -> new Username(""));
        assertThrows(DomainValidationException.class, () -> new Username(null));
    }

    @Test
    @DisplayName("Should throw exception when password is blank or null")
    void shouldThrowExceptionWhenPasswordInvalid() {
        assertThrows(DomainValidationException.class, () -> new Password(""));
        assertThrows(DomainValidationException.class, () -> new Password(null));
    }

    @Test
    @DisplayName("Should allow adding and removing roles")
    void shouldAddAndRemoveRoles() {
        User user = new User(new Username("admin@smartfinance.com"), new Password("SecretPassword123!"));

        user.addRole(Roles.ROLE_ADMIN);
        assertEquals(2, user.getRoles().size());
        assertTrue(user.getRoles().contains(Roles.ROLE_ADMIN));

        user.removeRole(Roles.ROLE_ADMIN);
        assertEquals(1, user.getRoles().size());
        assertFalse(user.getRoles().contains(Roles.ROLE_ADMIN));
    }

    @Test
    @DisplayName("Should activate pending user only after both email and identity are verified")
    void shouldActivatePendingUserOnlyAfterBothVerifications() {
        User user = User.registerPending(
                new Username("pending@smartfinance.com"),
                new Password("SecretPassword123!"),
                List.of(Roles.ROLE_USER)
        );

        assertEquals(AccountStatus.PENDING_VERIFICATION, user.getAccountStatus());
        assertFalse(user.isActive());
        assertFalse(user.isEmailVerified());
        assertFalse(user.isIdentityVerified());

        user.markEmailVerified();
        assertTrue(user.isEmailVerified());
        assertEquals(AccountStatus.PENDING_VERIFICATION, user.getAccountStatus());
        assertFalse(user.isActive());

        user.markIdentityVerified();
        assertTrue(user.isIdentityVerified());
        assertEquals(AccountStatus.ACTIVE, user.getAccountStatus());
        assertTrue(user.isActive());
    }

    @Test
    @DisplayName("Should detect expired pending users correctly")
    void shouldDetectExpiredPendingUsers() {
        User expiredPending = new User(
                1L,
                new Username("old@smartfinance.com"),
                new Password("SecretPassword123!"),
                List.of(Roles.ROLE_USER),
                0,
                false,
                null,
                AccountStatus.PENDING_VERIFICATION,
                false,
                false,
                Instant.now().minus(25, ChronoUnit.HOURS)
        );

        assertTrue(expiredPending.isPendingAndExpired(Instant.now().minus(24, ChronoUnit.HOURS)));
        assertFalse(expiredPending.isPendingAndExpired(Instant.now().minus(48, ChronoUnit.HOURS)));
    }
}
