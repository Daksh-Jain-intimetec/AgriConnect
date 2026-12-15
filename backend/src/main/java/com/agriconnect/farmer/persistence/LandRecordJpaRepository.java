package com.agriconnect.farmer.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LandRecordJpaRepository extends JpaRepository<LandRecordEntity, Long> {

    List<LandRecordEntity> findByFarmerIdAndActiveTrueOrderByIdAsc(Long farmerId);

    boolean existsByFarmerIdAndSurveyNumberAndVillageAndActiveTrue(Long farmerId, String surveyNumber, String village);
}
