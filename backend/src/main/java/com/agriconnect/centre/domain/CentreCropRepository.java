package com.agriconnect.centre.domain;

import java.util.List;
import java.util.Optional;

public interface CentreCropRepository {

    List<CentreCrop> findByCentre(long centreId);

    Optional<CentreCrop> find(long centreId, long cropId);

    /** Every centre-crop row that currently accepts the crop, at any centre. */
    List<CentreCrop> findAcceptingCrop(long cropId);

    /**
     * Returns the row for this centre and crop, creating it if needed, and holds a write lock on it until the
     * transaction ends. Rate changes for one centre and crop are serialised through this lock.
     */
    CentreCrop lock(long centreId, long cropId);

    CentreCrop save(CentreCrop centreCrop, long changedBy);
}
