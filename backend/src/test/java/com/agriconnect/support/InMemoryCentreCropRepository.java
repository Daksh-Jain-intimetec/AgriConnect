package com.agriconnect.support;

import com.agriconnect.centre.domain.CentreCrop;
import com.agriconnect.centre.domain.CentreCropRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class InMemoryCentreCropRepository implements CentreCropRepository {

    private final List<CentreCrop> store = new ArrayList<>();
    private long nextId = 1;
    private int locks;

    @Override
    public List<CentreCrop> findByCentre(long centreId) {
        return store.stream().filter(c -> c.centreId() == centreId).toList();
    }

    @Override
    public Optional<CentreCrop> find(long centreId, long cropId) {
        return store.stream().filter(c -> c.centreId() == centreId && c.cropId() == cropId).findFirst();
    }

    @Override
    public List<CentreCrop> findAcceptingCrop(long cropId) {
        return store.stream().filter(c -> c.cropId() == cropId && c.accepting()).toList();
    }

    @Override
    public CentreCrop lock(long centreId, long cropId) {
        locks++;
        return find(centreId, cropId).orElseGet(() -> save(CentreCrop.notAccepting(centreId, cropId), 0));
    }

    @Override
    public CentreCrop save(CentreCrop centreCrop, long changedBy) {
        CentreCrop stored = centreCrop.id() == null
                ? new CentreCrop(nextId++, centreCrop.centreId(), centreCrop.cropId(), centreCrop.accepting())
                : centreCrop;
        store.removeIf(c -> c.id().equals(stored.id()));
        store.add(stored);
        return stored;
    }

    public int locks() {
        return locks;
    }
}
