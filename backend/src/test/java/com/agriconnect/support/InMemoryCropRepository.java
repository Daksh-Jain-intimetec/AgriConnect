package com.agriconnect.support;

import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropRepository;
import com.agriconnect.crop.domain.CropSearch;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryCropRepository implements CropRepository {

    private final Map<Long, Crop> store = new LinkedHashMap<>();
    private long nextId = 1;

    @Override
    public List<Crop> findAllActive() {
        return store.values().stream().filter(Crop::active).toList();
    }

    @Override
    public List<Crop> findAll() {
        return List.copyOf(store.values());
    }

    @Override
    public Optional<Crop> findById(long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public boolean existsByCode(String code) {
        return store.values().stream().anyMatch(c -> c.code().equals(Crop.normaliseCode(code)));
    }

    @Override
    public Crop save(Crop crop) {
        long id = crop.id() == null ? nextId++ : crop.id();
        Crop stored = new Crop(id, crop.code(), crop.name(), crop.unit(), crop.qualityParameters(), crop.active());
        store.put(id, stored);
        return stored;
    }

    @Override
    public Page<Crop> search(CropSearch search, PageRequest pageRequest) {
        List<Crop> all = store.values().stream()
                .filter(c -> search.active() == null || c.active() == search.active())
                .toList();
        return new Page<>(all, pageRequest.page(), pageRequest.size(), all.size());
    }
}
