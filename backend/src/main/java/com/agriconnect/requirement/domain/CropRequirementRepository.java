package com.agriconnect.requirement.domain;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CropRequirementRepository {

    Optional<CropRequirement> findById(long id);

    /** Newest first. */
    List<CropRequirement> findByCentres(Collection<Long> centreIds, boolean currentOnly, LocalDate today);

    /** Open requirements ending today or later at active centres in the district, soonest first. */
    List<CropRequirement> findCurrentInDistrict(long districtId, LocalDate today);

    CropRequirement save(CropRequirement requirement);
}
