package com.agriconnect.support;

import com.agriconnect.farmer.domain.FarmerProfile;
import com.agriconnect.farmer.domain.FarmerProfileRepository;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryFarmerProfileRepository implements FarmerProfileRepository {

    private final Map<Long, FarmerProfile> byId = new HashMap<>();
    private long nextId = 1;

    @Override
    public Optional<FarmerProfile> findByUserId(long userId) {
        return byId.values().stream().filter(p -> p.userId() == userId).findFirst();
    }

    @Override
    public Optional<FarmerProfile> findById(long id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public List<FarmerProfile> findByIds(Collection<Long> ids) {
        return ids.stream().map(byId::get).filter(java.util.Objects::nonNull).toList();
    }

    @Override
    public Optional<FarmerProfile> lockByUserId(long userId) {
        return findByUserId(userId);
    }

    @Override
    public FarmerProfile save(FarmerProfile profile) {
        long id = profile.id() == null ? nextId++ : profile.id();
        FarmerProfile stored = new FarmerProfile(id, profile.userId(), profile.village(), profile.district(),
                profile.state(), profile.verificationStatus());
        byId.put(id, stored);
        return stored;
    }

    public int count() {
        return byId.size();
    }
}
