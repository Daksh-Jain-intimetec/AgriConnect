package com.agriconnect.identity.security;

import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.identity.domain.UserRepository;
import com.agriconnect.shared.domain.AuthenticationFailedException;
import java.util.EnumSet;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Resolves the caller from the verified token. It re-reads the account so a deactivated user is
 * locked out immediately, and so role changes apply without waiting for the token to expire.
 */
@Component
public class CurrentUserProvider {

    private final UserRepository users;

    public CurrentUserProvider(UserRepository users) {
        this.users = users;
    }

    public AuthenticatedUser current() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwt)) {
            throw new AuthenticationFailedException("Please log in to continue.");
        }
        long userId = Long.parseLong(jwt.getToken().getSubject());
        UserAccount user = users.findById(userId)
                .filter(UserAccount::isActive)
                .orElseThrow(() -> new AuthenticationFailedException("Your account is no longer active."));
        return new AuthenticatedUser(user.id(), user.fullName(), EnumSet.copyOf(user.roles()));
    }

    public AuthenticatedUser requireRole(Role role) {
        AuthenticatedUser user = current();
        if (!user.hasRole(role)) {
            throw new com.agriconnect.shared.domain.ForbiddenException("This action needs the " + role + " role.");
        }
        return user;
    }
}
