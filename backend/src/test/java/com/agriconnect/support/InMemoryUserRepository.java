package com.agriconnect.support;

import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.identity.domain.UserRepository;
import com.agriconnect.identity.domain.UserSearch;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Hand-written fake used instead of a mocking library. */
public class InMemoryUserRepository implements UserRepository {

    private final Map<Long, UserAccount> store = new LinkedHashMap<>();
    private long nextId = 1;

    @Override
    public Optional<UserAccount> findById(long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<UserAccount> findByIds(java.util.Collection<Long> ids) {
        return ids.stream().map(store::get).filter(java.util.Objects::nonNull).toList();
    }

    @Override
    public Optional<UserAccount> findByLogin(String emailOrMobile) {
        String login = emailOrMobile.trim();
        return store.values().stream()
                .filter(u -> u.email().equals(UserAccount.normaliseEmail(login)) || u.mobile().equals(login))
                .findFirst();
    }

    @Override
    public boolean existsByEmail(String email) {
        return store.values().stream().anyMatch(u -> u.email().equals(UserAccount.normaliseEmail(email)));
    }

    @Override
    public boolean existsByMobile(String mobile) {
        return store.values().stream().anyMatch(u -> u.mobile().equals(mobile.trim()));
    }

    @Override
    public boolean existsWithRole(Role role) {
        return store.values().stream().anyMatch(u -> u.hasRole(role));
    }

    @Override
    public UserAccount save(UserAccount user) {
        long id = user.id() == null ? nextId++ : user.id();
        UserAccount stored = new UserAccount(id, user.fullName(), user.email(), user.mobile(), user.passwordHash(),
                user.status(), user.roles(), user.createdAt());
        store.put(id, stored);
        return stored;
    }

    @Override
    public Page<UserAccount> search(UserSearch search, PageRequest pageRequest) {
        List<UserAccount> all = store.values().stream()
                .filter(u -> search.role() == null || u.hasRole(search.role()))
                .filter(u -> search.status() == null || u.status() == search.status())
                .toList();
        return new Page<>(all, pageRequest.page(), pageRequest.size(), all.size());
    }

    public int count() {
        return store.size();
    }
}
