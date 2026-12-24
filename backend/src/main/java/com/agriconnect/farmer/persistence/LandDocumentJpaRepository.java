package com.agriconnect.farmer.persistence;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LandDocumentJpaRepository extends JpaRepository<LandDocumentEntity, Long> {
    List<LandDocumentEntity> findByLandRecordIdOrderByUploadedAtAscIdAsc(Long landRecordId);

    List<LandDocumentEntity> findByLandRecordIdInOrderByUploadedAtAscIdAsc(Collection<Long> ids);

    int countByLandRecordId(Long landRecordId);
}
