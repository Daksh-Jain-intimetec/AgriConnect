package com.agriconnect.farmer.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LandDocumentRepository {

    List<LandDocument> findByLandRecord(long landRecordId);

    List<LandDocument> findByLandRecords(Collection<Long> landRecordIds);

    Optional<LandDocument> findById(long id);

    int countByLandRecord(long landRecordId);

    LandDocument save(LandDocument document);
}
