package com.agriconnect.identity.domain;

import java.util.Set;

/** The caller of the current request, derived from the verified token, never from request input. */
public record AuthenticatedUser(long userId, String fullName, Set<Role> roles) {

    public AuthenticatedUser {
        roles = Set.copyOf(roles);
    }

    public boolean hasRole(Role role) {
        return roles.contains(role);
    }

    public boolean isAdmin() {
        return hasRole(Role.ADMIN);
    }
}
