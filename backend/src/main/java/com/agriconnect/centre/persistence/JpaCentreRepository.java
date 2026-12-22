package com.agriconnect.centre.persistence;

import com.agriconnect.centre.domain.Centre;
import com.agriconnect.centre.domain.CentreRepository;
import com.agriconnect.centre.domain.CentreSearch;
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
public class JpaCentreRepository implements CentreRepository {

    private final CentreJpaRepository jpa;
    private final Clock clock;

    public JpaCentreRepository(CentreJpaRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    public Optional<Centre> findById(long id) {
        return jpa.findById(id).map(JpaCentreRepository::toDomain);
    }

    @Override
    public Optional<Centre> lockById(long id) {
        return jpa.lockById(id).map(JpaCentreRepository::toDomain);
    }

    @Override
    public List<Centre> findAll() {
        return jpa.findAll(org.springframework.data.domain.Sort.by("name")).stream().map(JpaCentreRepository::toDomain)
                .toList();
    }

    @Override
    public List<Centre> findAllActive() {
        return jpa.findByActiveTrueOrderByNameAsc().stream().map(JpaCentreRepository::toDomain).toList();
    }

    @Override
    public List<Centre> findByIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return jpa.findByIdInOrderByNameAsc(ids).stream().map(JpaCentreRepository::toDomain).toList();
    }

    @Override
    public boolean existsByCode(String code) {
        return jpa.existsByCode(Centre.normaliseCode(code));
    }

    @Override
    public Centre save(Centre centre) {
        LocalDateTime now = LocalDateTime.now(clock);
        CentreEntity entity = centre.id() == null
                ? new CentreEntity(centre.code(), now)
                : jpa.findById(centre.id()).orElseThrow(() -> new NotFoundException("Centre", centre.id()));
        entity.setName(centre.name());
        entity.setDistrict(centre.district());
        entity.setLocation(centre.location());
        entity.setActive(centre.active());
        entity.setUpdatedAt(now);
        return toDomain(jpa.save(entity));
    }

    @Override
    public Page<Centre> search(CentreSearch search, PageRequest pageRequest) {
        String text = blank(search.text()) ? null : "%" + search.text().trim().toLowerCase(Locale.ROOT) + "%";
        String district = blank(search.district()) ? null : search.district().trim().toLowerCase(Locale.ROOT);
        var pageable = org.springframework.data.domain.PageRequest.of(pageRequest.page(), pageRequest.size(),
                Sort.by(Sort.Direction.ASC, "name"));
        var result = jpa.search(text, district, search.active(), pageable);
        return new Page<>(result.getContent().stream().map(JpaCentreRepository::toDomain).toList(),
                pageRequest.page(), pageRequest.size(), result.getTotalElements());
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static Centre toDomain(CentreEntity e) {
        return new Centre(e.getId(), e.getCode(), e.getName(), e.getDistrict(), e.getLocation(), e.isActive());
    }
}
