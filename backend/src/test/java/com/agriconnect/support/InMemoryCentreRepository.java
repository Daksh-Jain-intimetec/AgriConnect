package com.agriconnect.support;

import com.agriconnect.centre.domain.Centre;
import com.agriconnect.centre.domain.CentreRepository;
import com.agriconnect.centre.domain.CentreSearch;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryCentreRepository implements CentreRepository {

    private final Map<Long, Centre> store = new LinkedHashMap<>();
    private long nextId = 1;

    @Override
    public Optional<Centre> lockById(long id) {
        return findById(id);
    }

    @Override
    public Optional<Centre> findById(long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Centre> findAll() {
        return store.values().stream().sorted(java.util.Comparator.comparing(Centre::name)).toList();
    }

    @Override
    public List<Centre> findAllActive() {
        return store.values().stream().filter(Centre::active).toList();
    }

    @Override
    public List<Centre> findByIds(Collection<Long> ids) {
        return store.values().stream().filter(c -> ids.contains(c.id())).toList();
    }

    @Override
    public boolean existsByCode(String code) {
        return store.values().stream().anyMatch(c -> c.code().equals(Centre.normaliseCode(code)));
    }

    @Override
    public Centre save(Centre centre) {
        long id = centre.id() == null ? nextId++ : centre.id();
        Centre stored = new Centre(id, centre.code(), centre.name(), centre.district(), centre.location(),
                centre.active());
        store.put(id, stored);
        return stored;
    }

    @Override
    public Page<Centre> search(CentreSearch search, PageRequest pageRequest) {
        List<Centre> all = List.copyOf(store.values());
        return new Page<>(all, pageRequest.page(), pageRequest.size(), all.size());
    }
}
