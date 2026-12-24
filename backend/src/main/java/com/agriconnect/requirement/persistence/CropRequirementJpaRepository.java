package com.agriconnect.requirement.persistence;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CropRequirementJpaRepository extends JpaRepository<CropRequirementEntity, Long> {

    @Query("""
            select r from CropRequirementEntity r
            where r.centreId in :centreIds
              and (:currentOnly = false or (r.status = 'OPEN' and r.neededTo >= :today))
            order by r.createdAt desc, r.id desc""")
    List<CropRequirementEntity> findByCentres(@Param("centreIds") Collection<Long> centreIds,
                                              @Param("currentOnly") boolean currentOnly,
                                              @Param("today") LocalDate today);

    @Query("""
            select r from CropRequirementEntity r, com.agriconnect.centre.persistence.CentreEntity c
            where c.id = r.centreId and c.active = true and c.district.id = :districtId
              and r.status = 'OPEN' and r.neededTo >= :today
            order by r.neededFrom asc, r.id asc""")
    List<CropRequirementEntity> findCurrentInDistrict(@Param("districtId") Long districtId,
                                                      @Param("today") LocalDate today);
}
