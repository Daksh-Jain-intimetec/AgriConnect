package com.agriconnect.crop.domain;

import java.util.List;
import java.util.Optional;

public interface CropRepository {

    List<Crop> findAllActive();

    Optional<Crop> findById(long id);
}
