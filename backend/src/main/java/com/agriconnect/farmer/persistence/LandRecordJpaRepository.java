package com.agriconnect.farmer.persistence;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LandRecordJpaRepository extends JpaRepository<LandRecordEntity, Long> {

    List<LandRecordEntity> findByFarmerIdAndActiveTrueOrderByIdAsc(Long farmerId);

    boolean existsByFarmerIdAndSurveyNumberAndVillageIdAndActiveTrue(Long farmerId, String surveyNumber,
                                                                     Long villageId);

    boolean existsByFarmerIdAndVerificationStatusAndActiveTrue(Long farmerId, String verificationStatus);

    Page<LandRecordEntity> findByVerificationStatusAndActiveTrueOrderBySubmittedAtAscIdAsc(String status,
                                                                                           Pageable pageable);
}
