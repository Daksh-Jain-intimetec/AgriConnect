package com.agriconnect.farmer.domain;

import java.util.List;
import java.util.Optional;

public interface DeclaredCropRepository {

    List<DeclaredCrop> findActiveByFarmer(long farmerId);

    Optional<DeclaredCrop> findById(long id);

    DeclaredCrop save(DeclaredCrop crop);
}
