package com.agriconnect.farmer.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface FarmerProfileRepository {

    Optional<FarmerProfile> findByUserId(long userId);

    Optional<FarmerProfile> findById(long id);

    List<FarmerProfile> findByIds(Collection<Long> ids);

    /**
     * The farmer's profile, write-locked until the transaction ends. Booking takes this lock so one farmer's
     * parallel requests are handled one after another.
     */
    Optional<FarmerProfile> lockByUserId(long userId);

    /** Users of active, not-rejected farmers in the district who have declared the crop. */
    List<Long> activeUserIdsGrowing(long districtId, long cropId);

    FarmerProfile save(FarmerProfile profile);
}
