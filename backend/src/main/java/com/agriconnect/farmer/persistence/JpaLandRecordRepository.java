package com.agriconnect.farmer.persistence;

import com.agriconnect.farmer.domain.LandRecord;
import com.agriconnect.farmer.domain.LandRecordRepository;
import com.agriconnect.farmer.domain.VerificationStatus;
import com.agriconnect.shared.domain.NotFoundException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaLandRecordRepository implements LandRecordRepository {

    private final LandRecordJpaRepository jpa;
    private final Clock clock;

    public JpaLandRecordRepository(LandRecordJpaRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    public List<LandRecord> findActiveByFarmer(long farmerId) {
        return jpa.findByFarmerIdAndActiveTrueOrderByIdAsc(farmerId).stream()
                .map(JpaLandRecordRepository::toDomain).toList();
    }

    @Override
    public Optional<LandRecord> findById(long id) {
        return jpa.findById(id).map(JpaLandRecordRepository::toDomain);
    }

    @Override
    public boolean existsActive(long farmerId, String surveyNumber, String village) {
        return jpa.existsByFarmerIdAndSurveyNumberAndVillageAndActiveTrue(farmerId, surveyNumber, village);
    }

    @Override
    public LandRecord save(LandRecord record) {
        LandRecordEntity entity = record.id() == null
                ? new LandRecordEntity(record.farmerId(), LocalDateTime.now(clock))
                : jpa.findById(record.id()).orElseThrow(() -> new NotFoundException("Land record", record.id()));
        entity.setSurveyNumber(record.surveyNumber());
        entity.setVillage(record.village());
        entity.setAreaAcres(record.areaAcres());
        entity.setVerificationStatus(record.verificationStatus().name());
        entity.setActive(record.active());
        return toDomain(jpa.save(entity));
    }

    private static LandRecord toDomain(LandRecordEntity e) {
        return new LandRecord(e.getId(), e.getFarmerId(), e.getSurveyNumber(), e.getVillage(), e.getAreaAcres(),
                VerificationStatus.valueOf(e.getVerificationStatus()), e.isActive());
    }
}
