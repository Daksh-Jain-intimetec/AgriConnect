package com.agriconnect.farmer.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.farmer.domain.DocumentStore;
import com.agriconnect.farmer.domain.FarmerProfile;
import com.agriconnect.farmer.domain.FarmerProfileRepository;
import com.agriconnect.farmer.domain.LandDocument;
import com.agriconnect.farmer.domain.LandDocumentRepository;
import com.agriconnect.farmer.domain.LandRecord;
import com.agriconnect.farmer.domain.LandRecordRepository;
import com.agriconnect.farmer.domain.Upload;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.location.application.LocationService;
import com.agriconnect.location.domain.LocationRef;
import com.agriconnect.location.domain.LocationSelection;
import com.agriconnect.notification.domain.NotificationCategory;
import com.agriconnect.notification.domain.Notifier;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.ValidationException;
import java.math.BigDecimal;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Land records with their documents. Farmers add and correct their own; admins verify or reject them
 * (see {@link LandVerificationService}). Only the owner and admins can open a document.
 */
@Service
public class LandRecordService {

    private final LandRecordRepository lands;
    private final LandDocumentRepository documents;
    private final DocumentStore store;
    private final FarmerProfileRepository profiles;
    private final LocationService locations;
    private final Notifier notifier;
    private final AuditRecorder audit;
    private final Clock clock;

    public LandRecordService(LandRecordRepository lands, LandDocumentRepository documents, DocumentStore store,
                             FarmerProfileRepository profiles, LocationService locations, Notifier notifier,
                             AuditRecorder audit, Clock clock) {
        this.lands = lands;
        this.documents = documents;
        this.store = store;
        this.profiles = profiles;
        this.locations = locations;
        this.notifier = notifier;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<LandWithDocuments> mine(AuthenticatedUser farmer) {
        return withDocuments(lands.findActiveByFarmer(profileOf(farmer).id()));
    }

    /** Declares a parcel with at least one supporting document. It waits for an admin to verify it. */
    @Transactional
    public LandWithDocuments add(AuthenticatedUser farmer, NewLand request, List<Upload> files) {
        FarmerProfile profile = profileOf(farmer);
        LocationRef location = locations.resolve(request.location(), true);
        LandRecord candidate = LandRecord.declare(profile.id(), request.surveyNumber(), location, request.address(),
                request.areaAcres(), clock.instant());
        requireFiles(files, 0);
        if (lands.existsActive(profile.id(), candidate.surveyNumber(), location.villageId())) {
            throw ValidationException.single("surveyNumber",
                    "You have already added this survey number in this village.");
        }
        LandRecord saved = lands.save(candidate);
        List<LandDocument> stored = storeAll(saved, files, farmer.userId());
        audit.record(AuditEntry.of(farmer.userId(), "LAND_RECORD_ADDED", "LandRecord", saved.id())
                .withChange(null, Map.of("surveyNumber", saved.surveyNumber(), "place", location.label(),
                        "documents", stored.size())));
        return new LandWithDocuments(saved, stored);
    }

    /** After a rejection: corrected address plus new documents, then back into the verification queue. */
    @Transactional
    public LandWithDocuments resubmit(AuthenticatedUser farmer, long landRecordId, String address,
                                      List<Upload> files) {
        LandRecord record = owned(farmer, landRecordId);
        LandRecord resubmitted = record.resubmit(address, clock.instant());
        requireFiles(files, documents.countByLandRecord(record.id()));
        LandRecord saved = lands.save(resubmitted);
        storeAll(saved, files, farmer.userId());
        audit.record(AuditEntry.of(farmer.userId(), "LAND_RECORD_RESUBMITTED", "LandRecord", saved.id())
                .withChange(Map.of("verificationStatus", record.verificationStatus().name()),
                        Map.of("verificationStatus", saved.verificationStatus().name())));
        return new LandWithDocuments(saved, documents.findByLandRecord(saved.id()));
    }

    /** More documents while the record is still waiting for review. */
    @Transactional
    public LandWithDocuments addDocuments(AuthenticatedUser farmer, long landRecordId, List<Upload> files) {
        LandRecord record = owned(farmer, landRecordId);
        record.requireOpenForDocuments();
        requireFiles(files, documents.countByLandRecord(record.id()));
        storeAll(record, files, farmer.userId());
        audit.record(AuditEntry.of(farmer.userId(), "LAND_DOCUMENT_ADDED", "LandRecord", record.id()));
        return new LandWithDocuments(record, documents.findByLandRecord(record.id()));
    }

    @Transactional
    public void remove(AuthenticatedUser farmer, long landRecordId) {
        LandRecord record = owned(farmer, landRecordId);
        lands.save(record.deactivate());
        audit.record(AuditEntry.of(farmer.userId(), "LAND_RECORD_REMOVED", "LandRecord", landRecordId));
    }

    /** The file for its owner or an admin. Anyone else is told it does not exist. */
    @Transactional(readOnly = true)
    public DocumentFile open(AuthenticatedUser user, long landRecordId, long documentId) {
        LandDocument document = documents.findById(documentId)
                .filter(d -> d.landRecordId() == landRecordId)
                .orElseThrow(() -> new NotFoundException("Document", documentId));
        LandRecord record = lands.findById(landRecordId)
                .orElseThrow(() -> new NotFoundException("Document", documentId));
        boolean owner = user.hasRole(Role.FARMER) && profiles.findByUserId(user.userId())
                .map(p -> p.id() == record.farmerId()).orElse(false);
        if (!owner && !user.isAdmin()) {
            throw new NotFoundException("Document", documentId);
        }
        return new DocumentFile(document, store.read(document.storageKey()));
    }

    List<LandWithDocuments> withDocuments(List<LandRecord> records) {
        Map<Long, List<LandDocument>> byRecord = documents.findByLandRecords(records.stream().map(LandRecord::id)
                .toList()).stream().collect(Collectors.groupingBy(LandDocument::landRecordId));
        return records.stream().map(r -> new LandWithDocuments(r, byRecord.getOrDefault(r.id(), List.of()))).toList();
    }

    private void requireFiles(List<Upload> files, int alreadyStored) {
        int count = files == null ? 0 : files.size();
        if (count == 0) {
            throw ValidationException.single("files", "Attach at least one document (PDF, JPG or PNG).");
        }
        if (count + alreadyStored > LandDocument.MAX_PER_RECORD) {
            throw ValidationException.single("files",
                    "A land record can have at most " + LandDocument.MAX_PER_RECORD + " documents.");
        }
        for (Upload file : files) {
            LandDocument.detectType(file.content()); // fail before anything is written
        }
    }

    private List<LandDocument> storeAll(LandRecord record, List<Upload> files, long uploadedBy) {
        Instant now = clock.instant();
        List<LandDocument> saved = new ArrayList<>();
        for (Upload file : files) {
            String type = LandDocument.detectType(file.content());
            String key = store.store(file.content(), LandDocument.extension(type));
            removeFileIfRolledBack(key);
            saved.add(documents.save(new LandDocument(null, record.id(), LandDocument.safeName(file.originalName(),
                    type), type, file.content().length, key, sha256(file.content()), uploadedBy, now)));
        }
        return saved;
    }

    /** The database row and the file go together: if the transaction fails, the file is deleted again. */
    private void removeFileIfRolledBack(String key) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    store.delete(key);
                }
            }
        });
    }

    private LandRecord owned(AuthenticatedUser farmer, long landRecordId) {
        LandRecord record = lands.findById(landRecordId)
                .orElseThrow(() -> new NotFoundException("Land record", landRecordId));
        try {
            record.requireOwnedBy(profileOf(farmer).id());
        } catch (ForbiddenException e) {
            throw new NotFoundException("Land record", landRecordId);
        }
        return record;
    }

    private FarmerProfile profileOf(AuthenticatedUser farmer) {
        return profiles.findByUserId(farmer.userId())
                .orElseThrow(() -> new NotFoundException("Farmer profile for user", farmer.userId()));
    }

    private static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    void notifyOutcome(LandRecord record, boolean verified) {
        notifier.toFarmer(record.farmerId(), NotificationCategory.VERIFICATION,
                verified ? "Land record verified" : "Land record needs changes",
                verified ? "Survey " + record.surveyNumber() + " in " + record.village()
                        + " is verified. You can now book slots."
                        : "Survey " + record.surveyNumber() + " was not verified: " + record.rejectionReason()
                        + " Correct it and send it again.",
                "/farmer/land-and-crops");
    }

    public record NewLand(String surveyNumber, LocationSelection location, String address, BigDecimal areaAcres) {
    }

    public record LandWithDocuments(LandRecord record, List<LandDocument> documents) {
    }

    public record DocumentFile(LandDocument document, byte[] content) {
    }
}
