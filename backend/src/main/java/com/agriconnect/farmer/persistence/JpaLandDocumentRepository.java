package com.agriconnect.farmer.persistence;

import com.agriconnect.farmer.domain.LandDocument;
import com.agriconnect.farmer.domain.LandDocumentRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public class JpaLandDocumentRepository implements LandDocumentRepository {


    private final LandDocumentJpaRepository jpa;
    private final Clock clock;

    public JpaLandDocumentRepository(LandDocumentJpaRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    public List<LandDocument> findByLandRecord(long landRecordId) {
        return jpa.findByLandRecordIdOrderByUploadedAtAscIdAsc(landRecordId).stream().map(this::toDomain).toList();
    }

    @Override
    public List<LandDocument> findByLandRecords(Collection<Long> landRecordIds) {
        if (landRecordIds.isEmpty()) {
            return List.of();
        }
        return jpa.findByLandRecordIdInOrderByUploadedAtAscIdAsc(landRecordIds).stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<LandDocument> findById(long id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public int countByLandRecord(long landRecordId) {
        return jpa.countByLandRecordId(landRecordId);
    }

    @Override
    public LandDocument save(LandDocument d) {
        var entity = new LandDocumentEntity(d.landRecordId(), d.originalName(), d.contentType(), d.sizeBytes(),
                d.storageKey(), d.sha256(), d.uploadedBy(), LocalDateTime.ofInstant(d.uploadedAt(), clock.getZone()));
        return toDomain(jpa.save(entity));
    }

    private LandDocument toDomain(LandDocumentEntity e) {
        return new LandDocument(e.getId(), e.getLandRecordId(), e.getOriginalName(), e.getContentType(),
                e.getSizeBytes(), e.getStorageKey(), e.getSha256(), e.getUploadedBy(),
                e.getUploadedAt().atZone(clock.getZone()).toInstant());
    }
}
