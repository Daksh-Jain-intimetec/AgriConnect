package com.agriconnect.farmer.persistence;

import com.agriconnect.farmer.domain.FarmerProfile;
import com.agriconnect.farmer.domain.FarmerProfileRepository;
import com.agriconnect.farmer.domain.VerificationStatus;
import com.agriconnect.location.persistence.JpaLocationRepository;
import com.agriconnect.location.persistence.LocationEntities;
import com.agriconnect.shared.domain.NotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JpaFarmerProfileRepository implements FarmerProfileRepository {

    private final FarmerProfileJpaRepository jpa;
    private final LocationEntities locations;
    private final NamedParameterJdbcTemplate jdbc;
    private final Clock clock;

    public JpaFarmerProfileRepository(FarmerProfileJpaRepository jpa, LocationEntities locations,
                                      NamedParameterJdbcTemplate jdbc, Clock clock) {
        this.jpa = jpa;
        this.locations = locations;
        this.jdbc = jdbc;
        this.clock = clock;
    }

    @Override
    public Optional<FarmerProfile> findByUserId(long userId) {
        return jpa.findByUserId(userId).map(this::toDomain);
    }

    @Override
    public Optional<FarmerProfile> findById(long id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public List<FarmerProfile> findByIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return jpa.findAllById(ids).stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<FarmerProfile> lockByUserId(long userId) {
        return jpa.lockByUserId(userId).map(this::toDomain);
    }

    @Override
    public List<Long> activeUserIdsGrowing(long districtId, long cropId) {
        return jdbc.queryForList("""
                SELECT DISTINCT fp.user_id
                FROM farmer_profiles fp
                JOIN users u ON u.id = fp.user_id AND u.status = 'ACTIVE'
                JOIN farmer_crops fc ON fc.farmer_id = fp.id AND fc.active = TRUE AND fc.crop_id = :cropId
                WHERE fp.district_id = :districtId AND fp.verification_status <> 'REJECTED'
                ORDER BY fp.user_id""", Map.of("districtId", districtId, "cropId", cropId), Long.class);
    }

    @Override
    public FarmerProfile save(FarmerProfile profile) {
        LocalDateTime now = LocalDateTime.now(clock);
        FarmerProfileEntity entity = profile.id() == null
                ? new FarmerProfileEntity(profile.userId(), profile.farmerCode(), now)
                : jpa.findById(profile.id()).orElseThrow(() -> new NotFoundException("Farmer profile", profile.id()));
        entity.setStateId(profile.location().stateId());
        entity.setDistrict(locations.district(profile.location()));
        entity.setVillage(locations.village(profile.location()));
        entity.setVerificationStatus(profile.verificationStatus().name());
        entity.setMobileVerifiedAt(profile.mobileVerifiedAt() == null ? null
                : LocalDateTime.ofInstant(profile.mobileVerifiedAt(), clock.getZone()));
        entity.setUpdatedAt(now);
        return toDomain(jpa.save(entity));
    }

    private FarmerProfile toDomain(FarmerProfileEntity e) {
        Instant verifiedAt = e.getMobileVerifiedAt() == null ? null
                : e.getMobileVerifiedAt().atZone(clock.getZone()).toInstant();
        return new FarmerProfile(e.getId(), e.getUserId(), e.getFarmerCode(),
                JpaLocationRepository.toRef(e.getDistrict(), e.getVillage()),
                VerificationStatus.valueOf(e.getVerificationStatus()), verifiedAt);
    }
}
