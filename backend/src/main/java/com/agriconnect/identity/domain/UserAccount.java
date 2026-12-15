package com.agriconnect.identity.domain;

import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ValidationException;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/** A person who can sign in. Holds the rules for status changes and role assignment. */
public final class UserAccount {

    private final Long id;
    private final String fullName;
    private final String email;
    private final String mobile;
    private final String passwordHash;
    private final AccountStatus status;
    private final Set<Role> roles;
    private final Instant createdAt;

    public UserAccount(Long id, String fullName, String email, String mobile, String passwordHash,
                       AccountStatus status, Set<Role> roles, Instant createdAt) {
        this.id = id;
        this.fullName = Objects.requireNonNull(fullName);
        this.email = Objects.requireNonNull(email);
        this.mobile = Objects.requireNonNull(mobile);
        this.passwordHash = Objects.requireNonNull(passwordHash);
        this.status = Objects.requireNonNull(status);
        this.roles = Set.copyOf(roles);
        this.createdAt = Objects.requireNonNull(createdAt);
        if (this.roles.isEmpty()) {
            throw new IllegalArgumentException("A user needs at least one role");
        }
    }

    public static UserAccount register(String fullName, String email, String mobile, String passwordHash,
                                       Set<Role> roles, Instant now) {
        return new UserAccount(null, fullName.trim(), normaliseEmail(email), mobile.trim(), passwordHash,
                AccountStatus.ACTIVE, roles, now);
    }

    public static String normaliseEmail(String email) {
        return email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    public UserAccount activate() {
        if (status == AccountStatus.ACTIVE) {
            throw new ConflictException("ALREADY_ACTIVE", "This account is already active.");
        }
        return withStatus(AccountStatus.ACTIVE);
    }

    public UserAccount deactivate() {
        if (status == AccountStatus.INACTIVE) {
            throw new ConflictException("ALREADY_INACTIVE", "This account is already inactive.");
        }
        return withStatus(AccountStatus.INACTIVE);
    }

    /** Farmers keep a separate self-service identity; staff roles are never mixed with FARMER. */
    public UserAccount assignRoles(Set<Role> newRoles) {
        if (newRoles == null || newRoles.isEmpty()) {
            throw ValidationException.single("roles", "Choose at least one role.");
        }
        if (newRoles.contains(Role.FARMER) && newRoles.size() > 1) {
            throw ValidationException.single("roles", "The farmer role cannot be combined with staff roles.");
        }
        return new UserAccount(id, fullName, email, mobile, passwordHash, status, EnumSet.copyOf(newRoles), createdAt);
    }

    public UserAccount withPasswordHash(String newHash) {
        return new UserAccount(id, fullName, email, mobile, newHash, status, roles, createdAt);
    }

    public UserAccount withContactDetails(String newFullName, String newEmail, String newMobile) {
        return new UserAccount(id, newFullName.trim(), normaliseEmail(newEmail), newMobile.trim(), passwordHash,
                status, roles, createdAt);
    }

    private UserAccount withStatus(AccountStatus newStatus) {
        return new UserAccount(id, fullName, email, mobile, passwordHash, newStatus, roles, createdAt);
    }

    public boolean isActive() {
        return status == AccountStatus.ACTIVE;
    }

    public boolean hasRole(Role role) {
        return roles.contains(role);
    }

    public Long id() { return id; }
    public String fullName() { return fullName; }
    public String email() { return email; }
    public String mobile() { return mobile; }
    public String passwordHash() { return passwordHash; }
    public AccountStatus status() { return status; }
    public Set<Role> roles() { return roles; }
    public Instant createdAt() { return createdAt; }
}
