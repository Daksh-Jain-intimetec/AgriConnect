package com.agriconnect.identity.persistence;

import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.identity.domain.UserRepository;
import com.agriconnect.identity.domain.UserSearch;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
public class JpaUserRepository implements UserRepository {

    private final UserJpaRepository jpa;
    private final Clock clock;

    public JpaUserRepository(UserJpaRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    public Optional<UserAccount> findById(long id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public List<UserAccount> findByIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return jpa.findAllById(ids).stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<UserAccount> findByLogin(String emailOrMobile) {
        String login = emailOrMobile.trim();
        Optional<UserEntity> found = login.contains("@")
                ? jpa.findByEmail(UserAccount.normaliseEmail(login))
                : jpa.findByMobile(login);
        return found.map(this::toDomain);
    }

    @Override
    public boolean existsByEmail(String email) {
        return jpa.existsByEmail(UserAccount.normaliseEmail(email));
    }

    @Override
    public boolean existsByMobile(String mobile) {
        return jpa.existsByMobile(mobile.trim());
    }

    @Override
    public boolean existsWithRole(Role role) {
        return jpa.existsWithRoleId(role.id());
    }

    @Override
    public UserAccount save(UserAccount user) {
        UserEntity entity = user.id() == null
                ? new UserEntity(null)
                : jpa.findById(user.id()).orElseThrow(() -> new NotFoundException("User", user.id()));
        UserMapper.copyToEntity(user, entity, LocalDateTime.now(clock), clock.getZone());
        return toDomain(jpa.save(entity));
    }

    @Override
    public Page<UserAccount> search(UserSearch search, PageRequest pageRequest) {
        String text = search.text() == null || search.text().isBlank()
                ? null : "%" + search.text().trim().toLowerCase(Locale.ROOT) + "%";
        Short roleId = search.role() == null ? null : search.role().id();
        String status = search.status() == null ? null : search.status().name();
        var pageable = org.springframework.data.domain.PageRequest.of(pageRequest.page(), pageRequest.size(),
                Sort.by(Sort.Direction.ASC, "id"));
        var result = jpa.search(text, roleId, status, pageable);
        return new Page<>(result.getContent().stream().map(this::toDomain).toList(),
                pageRequest.page(), pageRequest.size(), result.getTotalElements());
    }

    private UserAccount toDomain(UserEntity entity) {
        return UserMapper.toDomain(entity, clock.getZone());
    }
}
