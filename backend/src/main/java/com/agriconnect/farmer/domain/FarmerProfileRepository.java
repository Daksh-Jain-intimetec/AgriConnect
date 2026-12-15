package com.agriconnect.farmer.domain;

import java.util.Optional;

public interface FarmerProfileRepository {

    Optional<FarmerProfile> findByUserId(long userId);

    FarmerProfile save(FarmerProfile profile);
}
