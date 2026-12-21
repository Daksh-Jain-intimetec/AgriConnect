package com.agriconnect.farmer.persistence;

import com.agriconnect.farmer.domain.FarmerProfile;
import com.agriconnect.farmer.domain.FarmerProfileRepository;
import com.agriconnect.farmer.domain.VerificationStatus;
import com.agriconnect.shared.domain.NotFoundException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaFarmerProfileRepository implements FarmerProfileRepository {

    private final FarmerProfileJpaRepository jpa;
    private final Clock clock;

    public JpaFarmerProfileRepository(FarmerProfileJpaRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    public Optional<FarmerProfile> findByUserId(long userId) {
        return jpa.findByUserId(userId).map(JpaFarmerProfileRepository::toDomain);
    }

    @Override
    public Optional<FarmerProfile> findById(long id) {
        return jpa.findById(id).map(JpaFarmerProfileRepository::toDomain);
    }

    @Override
    public List<FarmerProfile> findByIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return jpa.findAllById(ids).stream().map(JpaFarmerProfileRepository::toDomain).toList();
    }

    @Override
    public Optional<FarmerProfile> lockByUserId(long userId) {
        return jpa.lockByUserId(userId).map(JpaFarmerProfileRepository::toDomain);
    }

    @Override
    public FarmerProfile save(FarmerProfile profile) {
        LocalDateTime now = LocalDateTime.now(clock);
        FarmerProfileEntity entity = profile.id() == null
                ? new FarmerProfileEntity(profile.userId(), now)
                : jpa.findById(profile.id()).orElseThrow(() -> new NotFoundException("Farmer profile", profile.id()));
        entity.setVillage(profile.village());
        entity.setDistrict(profile.district());
        entity.setState(profile.state());
        entity.setVerificationStatus(profile.verificationStatus().name());
        entity.setUpdatedAt(now);
        return toDomain(jpa.save(entity));
    }

    private static FarmerProfile toDomain(FarmerProfileEntity e) {
        return new FarmerProfile(e.getId(), e.getUserId(), e.getVillage(), e.getDistrict(), e.getState(),
                VerificationStatus.valueOf(e.getVerificationStatus()));
    }
}
