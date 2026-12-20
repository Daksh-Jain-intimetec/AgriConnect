package com.agriconnect.crop.domain;

import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.util.List;
import java.util.Optional;

public interface CropRepository {

    List<Crop> findAllActive();

    /** Every crop, active or not, so historical records can still show a name. */
    List<Crop> findAll();

    Optional<Crop> findById(long id);

    boolean existsByCode(String code);

    Crop save(Crop crop);

    Page<Crop> search(CropSearch search, PageRequest pageRequest);
}
