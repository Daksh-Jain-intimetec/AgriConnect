package com.agriconnect.farmer.persistence;

import com.agriconnect.farmer.domain.FarmerProfile;
import com.agriconnect.farmer.domain.FarmerProfileRepository;
import com.agriconnect.farmer.domain.VerificationStatus;
import com.agriconnect.shared.domain.NotFoundException;
import java.time.Clock;
import java.time.LocalDateTime;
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
