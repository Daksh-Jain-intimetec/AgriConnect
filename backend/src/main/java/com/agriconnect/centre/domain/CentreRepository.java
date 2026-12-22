package com.agriconnect.centre.domain;

import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CentreRepository {

    Optional<Centre> findById(long id);

    /** The centre, write-locked until the transaction ends. Used to hand out queue numbers one at a time. */
    Optional<Centre> lockById(long id);

    List<Centre> findAllActive();

    /** Every centre, active or not, by name. */
    List<Centre> findAll();

    List<Centre> findByIds(Collection<Long> ids);

    boolean existsByCode(String code);

    Centre save(Centre centre);

    Page<Centre> search(CentreSearch search, PageRequest pageRequest);
}
