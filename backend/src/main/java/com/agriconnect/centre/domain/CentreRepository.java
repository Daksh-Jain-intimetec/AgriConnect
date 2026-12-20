package com.agriconnect.centre.domain;

import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CentreRepository {

    Optional<Centre> findById(long id);

    List<Centre> findAllActive();

    List<Centre> findByIds(Collection<Long> ids);

    boolean existsByCode(String code);

    Centre save(Centre centre);

    Page<Centre> search(CentreSearch search, PageRequest pageRequest);
}
