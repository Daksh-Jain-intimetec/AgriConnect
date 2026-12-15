package com.agriconnect.identity.web;

import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.UserAccount;
import java.time.Instant;
import java.util.List;
import java.util.Set;

/** Request and response bodies for identity endpoints. Entities and domain objects are never serialised directly. */
public final class IdentityDtos {

    private IdentityDtos() {
    }

    public record LoginRequest(String login, String password) {
    }

    public record LoginResponse(String token, Instant expiresAt, UserSummary user) {
    }

    public record UserSummary(long id, String fullName, String email, String mobile, String status,
                              List<String> roles) {

        public static UserSummary from(UserAccount user) {
            return new UserSummary(user.id(), user.fullName(), user.email(), user.mobile(), user.status().name(),
                    user.roles().stream().map(Role::name).sorted().toList());
        }
    }

    public record CreateStaffRequest(String fullName, String email, String mobile, String password, Role role) {
    }

    public record StatusChangeRequest(boolean active, String reason) {
    }

    public record RoleAssignmentRequest(Set<Role> roles) {
    }

    public record TemporaryPasswordResponse(String temporaryPassword) {
    }
}
