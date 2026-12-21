package com.agriconnect.support;

import com.agriconnect.centre.domain.RateConfig;
import com.agriconnect.centre.domain.RateConfigRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryRateConfigRepository implements RateConfigRepository {

    private final Map<Long, RateConfig> store = new LinkedHashMap<>();
    private long nextId = 1;

    @Override
    public Optional<RateConfig> findById(long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<RateConfig> findByCentreAndCrop(long centreId, long cropId) {
        return store.values().stream().filter(r -> r.centreId() == centreId && r.cropId() == cropId).toList();
    }

    @Override
    public List<RateConfig> findByCentre(long centreId) {
        return store.values().stream().filter(r -> r.centreId() == centreId).toList();
    }

    @Override
    public RateConfig save(RateConfig rate, long changedBy) {
        long id = rate.id() == null ? nextId++ : rate.id();
        RateConfig stored = new RateConfig(id, rate.centreId(), rate.cropId(), rate.ratePerUnit(), rate.deductions(),
                rate.effectiveFrom(), rate.effectiveTo(), rate.priority(), rate.active());
        store.put(id, stored);
        return stored;
    }

    /** Puts a rate in directly, bypassing the "no back-dated rates" rule, to set up history. */
    public RateConfig seed(RateConfig rate) {
        return save(rate, 0);
    }

    public void clear() {
        store.clear();
    }
}
