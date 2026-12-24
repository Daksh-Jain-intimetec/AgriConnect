package com.agriconnect.farmer.persistence;

import com.agriconnect.farmer.domain.LandRecord;
import com.agriconnect.farmer.domain.LandRecordRepository;
import com.agriconnect.farmer.domain.VerificationStatus;
import com.agriconnect.location.persistence.JpaLocationRepository;
import com.agriconnect.location.persistence.LocationEntities;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaLandRecordRepository implements LandRecordRepository {

    private final LandRecordJpaRepository jpa;
    private final LocationEntities locations;
    private final Clock clock;

    public JpaLandRecordRepository(LandRecordJpaRepository jpa, LocationEntities locations, Clock clock) {
        this.jpa = jpa;
        this.locations = locations;
        this.clock = clock;
    }

    @Override
    public List<LandRecord> findActiveByFarmer(long farmerId) {
        return jpa.findByFarmerIdAndActiveTrueOrderByIdAsc(farmerId).stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<LandRecord> findById(long id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public boolean existsActive(long farmerId, String surveyNumber, long villageId) {
        return jpa.existsByFarmerIdAndSurveyNumberAndVillageIdAndActiveTrue(farmerId, surveyNumber, villageId);
    }

    @Override
    public boolean hasVerified(long farmerId) {
        return jpa.existsByFarmerIdAndVerificationStatusAndActiveTrue(farmerId, VerificationStatus.VERIFIED.name());
    }

    @Override
    public Page<LandRecord> findByStatus(VerificationStatus status, PageRequest pageRequest) {
        var result = jpa.findByVerificationStatusAndActiveTrueOrderBySubmittedAtAscIdAsc(status.name(),
                org.springframework.data.domain.PageRequest.of(pageRequest.page(), pageRequest.size()));
        return new Page<>(result.getContent().stream().map(this::toDomain).toList(), pageRequest.page(),
                pageRequest.size(), result.getTotalElements());
    }

    @Override
    public LandRecord save(LandRecord record) {
        LocalDateTime now = LocalDateTime.now(clock);
        LandRecordEntity entity = record.id() == null
                ? new LandRecordEntity(record.farmerId(), now)
                : jpa.findById(record.id()).orElseThrow(() -> new NotFoundException("Land record", record.id()));
        entity.setSurveyNumber(record.surveyNumber());
        entity.setStateId(record.location().stateId());
        entity.setDistrict(locations.district(record.location()));
        entity.setVillage(locations.village(record.location()));
        entity.setAddress(record.address());
        entity.setAreaAcres(record.areaAcres());
        entity.setVerificationStatus(record.verificationStatus().name());
        entity.setRejectionReason(record.rejectionReason());
        entity.setReviewedBy(record.reviewedBy());
        entity.setReviewedAt(local(record.reviewedAt()));
        entity.setSubmittedAt(local(record.submittedAt()));
        entity.setActive(record.active());
        entity.setUpdatedAt(now);
        return toDomain(jpa.save(entity));
    }

    private LocalDateTime local(Instant instant) {
        return instant == null ? null : LocalDateTime.ofInstant(instant, clock.getZone());
    }

    private Instant instant(LocalDateTime value) {
        return value == null ? null : value.atZone(clock.getZone()).toInstant();
    }

    private LandRecord toDomain(LandRecordEntity e) {
        return new LandRecord(e.getId(), e.getFarmerId(), e.getSurveyNumber(),
                JpaLocationRepository.toRef(e.getDistrict(), e.getVillage()), e.getAddress(), e.getAreaAcres(),
                VerificationStatus.valueOf(e.getVerificationStatus()), e.getRejectionReason(), e.getReviewedBy(),
                instant(e.getReviewedAt()), instant(e.getSubmittedAt()), e.isActive());
    }
}
