package com.agriconnect.identity.domain;

import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserRepository {

    Optional<UserAccount> findById(long id);

    List<UserAccount> findByIds(Collection<Long> ids);

    /** Looks up by email (case-insensitive) or by mobile number. */
    Optional<UserAccount> findByLogin(String emailOrMobile);

    boolean existsByEmail(String email);

    boolean existsByMobile(String mobile);

    boolean existsWithRole(Role role);

    UserAccount save(UserAccount user);

    Page<UserAccount> search(UserSearch search, PageRequest pageRequest);
}
