package com.agriconnect.farmer.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.farmer.application.LandRecordService.LandWithDocuments;
import com.agriconnect.farmer.domain.FarmerProfile;
import com.agriconnect.farmer.domain.FarmerProfileRepository;
import com.agriconnect.farmer.domain.LandRecord;
import com.agriconnect.farmer.domain.LandRecordRepository;
import com.agriconnect.farmer.domain.VerificationStatus;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.identity.domain.UserRepository;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The admin's land verification queue. A decision is final until the farmer sends a corrected record. */
@Service
public class LandVerificationService {

    private final LandRecordRepository lands;
    private final LandRecordService landRecords;
    private final FarmerProfileRepository profiles;
    private final UserRepository users;
    private final AuditRecorder audit;
    private final Clock clock;

    public LandVerificationService(LandRecordRepository lands, LandRecordService landRecords,
                                   FarmerProfileRepository profiles, UserRepository users, AuditRecorder audit,
                                   Clock clock) {
        this.lands = lands;
        this.landRecords = landRecords;
        this.profiles = profiles;
        this.users = users;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Page<ReviewItem> queue(AuthenticatedUser admin, VerificationStatus status, PageRequest pageRequest) {
        requireAdmin(admin);
        Page<LandRecord> page = lands.findByStatus(status == null ? VerificationStatus.PENDING : status, pageRequest);
        Map<Long, FarmerProfile> farmers = profiles.findByIds(page.items().stream().map(LandRecord::farmerId)
                .collect(Collectors.toSet())).stream().collect(Collectors.toMap(FarmerProfile::id, Function.identity()));
        Map<Long, UserAccount> accounts = users.findByIds(farmers.values().stream().map(FarmerProfile::userId)
                .collect(Collectors.toSet())).stream().collect(Collectors.toMap(UserAccount::id, Function.identity()));
        List<LandWithDocuments> withDocs = landRecords.withDocuments(page.items());
        List<ReviewItem> items = withDocs.stream().map(l -> {
            FarmerProfile farmer = farmers.get(l.record().farmerId());
            UserAccount account = farmer == null ? null : accounts.get(farmer.userId());
            return new ReviewItem(l, farmer, account);
        }).toList();
        return new Page<>(items, page.page(), page.size(), page.totalItems());
    }

    /** Land records of one farmer, for the admin's user screen. */
    @Transactional(readOnly = true)
    public List<LandWithDocuments> forFarmer(AuthenticatedUser admin, long farmerProfileId) {
        requireAdmin(admin);
        return landRecords.withDocuments(lands.findActiveByFarmer(farmerProfileId));
    }

    @Transactional
    public LandRecord approve(AuthenticatedUser admin, long landRecordId) {
        requireAdmin(admin);
        LandRecord before = load(landRecordId);
        LandRecord saved = lands.save(before.approve(admin.userId(), clock.instant()));
        audit.record(AuditEntry.of(admin.userId(), "LAND_RECORD_VERIFIED", "LandRecord", landRecordId)
                .withChange(Map.of("verificationStatus", before.verificationStatus().name()),
                        Map.of("verificationStatus", saved.verificationStatus().name())));
        landRecords.notifyOutcome(saved, true);
        return saved;
    }

    @Transactional
    public LandRecord reject(AuthenticatedUser admin, long landRecordId, String reason) {
        requireAdmin(admin);
        LandRecord before = load(landRecordId);
        LandRecord saved = lands.save(before.reject(admin.userId(), reason, clock.instant()));
        audit.record(AuditEntry.of(admin.userId(), "LAND_RECORD_REJECTED", "LandRecord", landRecordId)
                .withChange(Map.of("verificationStatus", before.verificationStatus().name()),
                        Map.of("verificationStatus", saved.verificationStatus().name()))
                .withReason(saved.rejectionReason()));
        landRecords.notifyOutcome(saved, false);
        return saved;
    }

    private LandRecord load(long id) {
        return lands.findById(id).orElseThrow(() -> new NotFoundException("Land record", id));
    }

    private static void requireAdmin(AuthenticatedUser user) {
        if (!user.isAdmin()) {
            throw new ForbiddenException("Only admins verify land records.");
        }
    }

    public record ReviewItem(LandWithDocuments land, FarmerProfile farmer, UserAccount account) {
    }
}
