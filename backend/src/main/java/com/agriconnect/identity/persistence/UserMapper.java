package com.agriconnect.identity.persistence;

import com.agriconnect.identity.domain.AccountStatus;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.UserAccount;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

final class UserMapper {

    private UserMapper() {
    }

    static UserAccount toDomain(UserEntity entity, ZoneId zone) {
        Set<Role> roles = entity.getRoleIds().stream().map(Role::fromId)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(Role.class)));
        return new UserAccount(entity.getId(), entity.getFullName(), entity.getEmail(), entity.getMobile(),
                entity.getPasswordHash(), AccountStatus.valueOf(entity.getStatus()), roles,
                entity.getCreatedAt().atZone(zone).toInstant());
    }

    static void copyToEntity(UserAccount user, UserEntity entity, LocalDateTime now, ZoneId zone) {
        entity.setFullName(user.fullName());
        entity.setEmail(user.email());
        entity.setMobile(user.mobile());
        entity.setPasswordHash(user.passwordHash());
        entity.setStatus(user.status().name());
        entity.setRoleIds(user.roles().stream().map(Role::id).collect(Collectors.toSet()));
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(LocalDateTime.ofInstant(user.createdAt(), zone));
        }
        entity.setUpdatedAt(now);
    }
}
