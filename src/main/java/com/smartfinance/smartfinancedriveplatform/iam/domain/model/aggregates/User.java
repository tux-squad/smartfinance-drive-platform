package com.smartfinance.smartfinancedriveplatform.iam.domain.model.aggregates;

import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.AccountStatus;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.Password;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.Roles;
import com.smartfinance.smartfinancedriveplatform.iam.domain.model.valueobjects.Username;
import com.smartfinance.smartfinancedriveplatform.shared.domain.exceptions.DomainValidationException;
import com.smartfinance.smartfinancedriveplatform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;

import lombok.Getter;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * User aggregate root in the IAM Bounded Context.
 * Controls access identity, encrypted credentials, user roles, verification lifecycle, and login lockout.
 */
@Getter
public class User extends AbstractDomainAggregateRoot<User> {

    private Long id;
    private Username username;
    private Password password;
    private final List<Roles> roles = new ArrayList<>();
    private int failedLoginAttempts;
    private boolean accountLocked;
    private LocalDateTime lockoutUntil;
    private AccountStatus accountStatus;
    private boolean emailVerified;
    private boolean identityVerified;
    private Instant createdAt;
    private boolean termsAccepted = true;
    private Instant termsAcceptedAt;

    /**
     * Full reconstitution constructor for persistence adapters.
     */
    public User(Long id,
                Username username,
                Password password,
                List<Roles> roles,
                int failedLoginAttempts,
                boolean accountLocked,
                LocalDateTime lockoutUntil,
                AccountStatus accountStatus,
                boolean emailVerified,
                boolean identityVerified,
                Instant createdAt) {
        this.id = id;
        this.username = username;
        this.password = password;
        if (roles != null) {
            this.roles.addAll(roles);
        }
        this.failedLoginAttempts = failedLoginAttempts;
        this.accountLocked = accountLocked;
        this.lockoutUntil = lockoutUntil;
        this.accountStatus = accountStatus != null ? accountStatus : AccountStatus.ACTIVE;
        this.emailVerified = emailVerified;
        this.identityVerified = identityVerified;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
    }

    /**
     * Reconstitution constructor for persistence adapters and legacy tests.
     */
    public User(Long id, Username username, Password password, List<Roles> roles, int failedLoginAttempts, boolean accountLocked, LocalDateTime lockoutUntil) {
        this(id, username, password, roles, failedLoginAttempts, accountLocked, lockoutUntil, AccountStatus.ACTIVE, true, true, Instant.now());
    }

    public User(Long id, Username username, Password password, List<Roles> roles) {
        this(id, username, password, roles, 0, false, null, AccountStatus.ACTIVE, true, true, Instant.now());
    }

    /**
     * Creation constructor for new user registration.
     */
    public User(Username username, Password password) {
        this(username, password, List.of(Roles.ROLE_USER));
    }

    /**
     * Creation constructor specifying custom initial roles.
     */
    public User(Username username, Password password, List<Roles> roles) {
        setUsername(username);
        setPassword(password);
        if (roles != null && !roles.isEmpty()) {
            this.roles.addAll(roles);
        } else {
            this.roles.add(Roles.ROLE_USER);
        }
        this.failedLoginAttempts = 0;
        this.accountLocked = false;
        this.lockoutUntil = null;
        this.accountStatus = AccountStatus.ACTIVE;
        this.emailVerified = true;
        this.identityVerified = true;
        this.createdAt = Instant.now();
    }

    /**
     * Creates a new user in {@link AccountStatus#PENDING_VERIFICATION} state requiring email and identity verification.
     */
    public static User registerPending(Username username, Password password, List<Roles> roles) {
        User user = new User(username, password, roles);
        user.accountStatus = AccountStatus.PENDING_VERIFICATION;
        user.emailVerified = false;
        user.identityVerified = false;
        user.createdAt = Instant.now();
        return user;
    }

    public void setUsername(Username username) {
        if (username == null) {
            throw new DomainValidationException("iam.error.username.required");
        }
        this.username = username;
    }

    public void setPassword(Password password) {
        if (password == null) {
            throw new DomainValidationException("iam.error.password.required");
        }
        this.password = password;
    }

    public List<Roles> getRoles() {
        return Collections.unmodifiableList(roles);
    }

    public User addRole(Roles role) {
        if (role == null) {
            throw new DomainValidationException("iam.error.role.required");
        }
        if (!this.roles.contains(role)) {
            this.roles.add(role);
        }
        return this;
    }

    public User removeRole(Roles role) {
        if (role != null) {
            this.roles.remove(role);
        }
        return this;
    }

    public boolean isAccountLocked() {
        if (accountLocked && lockoutUntil != null) {
            if (LocalDateTime.now().isAfter(lockoutUntil)) {
                this.accountLocked = false;
                this.failedLoginAttempts = 0;
                this.lockoutUntil = null;
                return false;
            }
            return true;
        }
        return false;
    }

    public void recordFailedLoginAttempt() {
        this.failedLoginAttempts++;
        if (this.failedLoginAttempts >= 5) {
            this.accountLocked = true;
            this.lockoutUntil = LocalDateTime.now().plusMinutes(15);
        }
    }

    public void resetFailedLoginAttempts() {
        this.failedLoginAttempts = 0;
        this.accountLocked = false;
        this.lockoutUntil = null;
    }

    /**
     * Marks the user's email address as verified and activates the account if identity is also verified.
     */
    public void markEmailVerified() {
        this.emailVerified = true;
        if (this.identityVerified) {
            this.accountStatus = AccountStatus.ACTIVE;
        }
    }

    /**
     * Marks the user's personal identity (DNI) as verified and activates the account if email is also verified.
     */
    public void markIdentityVerified() {
        this.identityVerified = true;
        if (this.emailVerified) {
            this.accountStatus = AccountStatus.ACTIVE;
        }
    }

    /**
     * Returns true if the user is still pending verification and was created before the given cutoff.
     */
    public boolean isPendingAndExpired(Instant cutoff) {
        return this.accountStatus == AccountStatus.PENDING_VERIFICATION
                && this.createdAt != null
                && cutoff != null
                && this.createdAt.isBefore(cutoff);
    }

    /**
     * Returns true if the account has completed onboarding verification and is active.
     */
    public boolean isActive() {
        return this.accountStatus == AccountStatus.ACTIVE;
    }

    public User withTermsAcceptance(boolean termsAccepted, Instant termsAcceptedAt) {
        this.termsAccepted = termsAccepted;
        this.termsAcceptedAt = termsAcceptedAt;
        return this;
    }
}
