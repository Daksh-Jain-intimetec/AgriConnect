package com.agriconnect.farmer.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropRepository;
import com.agriconnect.farmer.domain.DeclaredCrop;
import com.agriconnect.farmer.domain.DeclaredCropRepository;
import com.agriconnect.farmer.domain.FarmerProfile;
import com.agriconnect.farmer.domain.FarmerProfileRepository;
import com.agriconnect.farmer.domain.LandRecord;
import com.agriconnect.farmer.domain.LandRecordRepository;
import com.agriconnect.farmer.domain.Season;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.identity.domain.UserRepository;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.shared.domain.Validator;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Self-service profile, land and crop records. The farmer is always taken from the token, never the request. */
@Service
public class FarmerProfileService {

    private static final BigDecimal MAX_AREA_ACRES = new BigDecimal("10000");

    private final UserRepository users;
    private final FarmerProfileRepository profiles;
    private final LandRecordRepository lands;
    private final DeclaredCropRepository declaredCrops;
    private final CropRepository crops;
    private final AuditRecorder audit;

    public FarmerProfileService(UserRepository users, FarmerProfileRepository profiles, LandRecordRepository lands,
                                DeclaredCropRepository declaredCrops, CropRepository crops, AuditRecorder audit) {
        this.users = users;
        this.profiles = profiles;
        this.lands = lands;
        this.declaredCrops = declaredCrops;
        this.crops = crops;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public ProfileDetails profile(AuthenticatedUser farmer) {
        return new ProfileDetails(account(farmer), profileOf(farmer));
    }

    @Transactional
    public ProfileDetails updateProfile(AuthenticatedUser farmer, ProfileUpdate update) {
        update.validate();
        UserAccount account = account(farmer);
        FarmerProfile profile = profileOf(farmer);
        rejectContactClash(account, update);
        UserAccount savedAccount = users.save(account.withContactDetails(update.fullName(), update.email(),
                update.mobile()));
        FarmerProfile savedProfile = profiles.save(profile.withLocation(update.village(), update.district(),
                update.state()));
        audit.record(AuditEntry.of(farmer.userId(), "PROFILE_UPDATED", "FarmerProfile", profile.id())
                .withChange(Map.of("district", profile.district()), Map.of("district", savedProfile.district())));
        return new ProfileDetails(savedAccount, savedProfile);
    }

    @Transactional(readOnly = true)
    public List<LandRecord> landRecords(AuthenticatedUser farmer) {
        return lands.findActiveByFarmer(profileOf(farmer).id());
    }

    @Transactional
    public LandRecord addLandRecord(AuthenticatedUser farmer, String surveyNumber, String village, BigDecimal area) {
        new Validator()
                .required("surveyNumber", surveyNumber, "Survey or reference number")
                .maxLength("surveyNumber", surveyNumber, 50, "Survey or reference number")
                .required("village", village, "Village")
                .maxLength("village", village, 120, "Village")
                .required("areaAcres", area, "Area")
                .positive("areaAcres", area, "Area")
                .check(area == null || area.compareTo(MAX_AREA_ACRES) <= 0, "areaAcres", "Area looks too large.")
                .throwIfInvalid();
        long farmerId = profileOf(farmer).id();
        if (lands.existsActive(farmerId, surveyNumber.trim(), village.trim())) {
            throw ValidationException.single("surveyNumber", "You have already added this survey number in this village.");
        }
        LandRecord saved = lands.save(LandRecord.declare(farmerId, surveyNumber, village, area));
        audit.record(AuditEntry.of(farmer.userId(), "LAND_RECORD_ADDED", "LandRecord", saved.id()));
        return saved;
    }

    @Transactional
    public void removeLandRecord(AuthenticatedUser farmer, long landRecordId) {
        LandRecord record = lands.findById(landRecordId)
                .orElseThrow(() -> new NotFoundException("Land record", landRecordId));
        record.requireOwnedBy(profileOf(farmer).id());
        lands.save(record.deactivate());
        audit.record(AuditEntry.of(farmer.userId(), "LAND_RECORD_REMOVED", "LandRecord", landRecordId));
    }

    @Transactional(readOnly = true)
    public List<DeclaredCrop> declaredCrops(AuthenticatedUser farmer) {
        return declaredCrops.findActiveByFarmer(profileOf(farmer).id());
    }

    @Transactional
    public DeclaredCrop declareCrop(AuthenticatedUser farmer, Long cropId, Season season, BigDecimal area) {
        new Validator()
                .required("cropId", cropId, "Crop")
                .required("season", season, "Season")
                .required("areaAcres", area, "Area")
                .positive("areaAcres", area, "Area")
                .throwIfInvalid();
        Crop crop = crops.findById(cropId).filter(Crop::active)
                .orElseThrow(() -> ValidationException.single("cropId", "Choose an available crop."));
        long farmerId = profileOf(farmer).id();
        boolean duplicate = declaredCrops.findActiveByFarmer(farmerId).stream()
                .anyMatch(existing -> existing.cropId() == crop.id() && existing.season() == season);
        if (duplicate) {
            throw new ConflictException("CROP_ALREADY_DECLARED",
                    crop.name() + " is already declared for the " + season + " season.");
        }
        DeclaredCrop saved = declaredCrops.save(DeclaredCrop.declare(farmerId, crop.id(), season, area));
        audit.record(AuditEntry.of(farmer.userId(), "CROP_DECLARED", "DeclaredCrop", saved.id()));
        return saved;
    }

    @Transactional
    public void removeDeclaredCrop(AuthenticatedUser farmer, long declaredCropId) {
        DeclaredCrop declared = declaredCrops.findById(declaredCropId)
                .orElseThrow(() -> new NotFoundException("Crop declaration", declaredCropId));
        declared.requireOwnedBy(profileOf(farmer).id());
        declaredCrops.save(declared.deactivate());
        audit.record(AuditEntry.of(farmer.userId(), "CROP_DECLARATION_REMOVED", "DeclaredCrop", declaredCropId));
    }

    private UserAccount account(AuthenticatedUser farmer) {
        return users.findById(farmer.userId()).orElseThrow(() -> new NotFoundException("User", farmer.userId()));
    }

    private FarmerProfile profileOf(AuthenticatedUser farmer) {
        return profiles.findByUserId(farmer.userId())
                .orElseThrow(() -> new NotFoundException("Farmer profile for user", farmer.userId()));
    }

    private void rejectContactClash(UserAccount account, ProfileUpdate update) {
        Validator validator = new Validator();
        if (!UserAccount.normaliseEmail(update.email()).equals(account.email())) {
            validator.check(!users.existsByEmail(update.email()), "email", "This email is used by another account.");
        }
        if (!update.mobile().trim().equals(account.mobile())) {
            validator.check(!users.existsByMobile(update.mobile()), "mobile",
                    "This mobile number is used by another account.");
        }
        validator.throwIfInvalid();
    }

    public record ProfileDetails(UserAccount account, FarmerProfile profile) {
    }

    public record ProfileUpdate(String fullName, String email, String mobile, String village, String district,
                                String state) {

        void validate() {
            new Validator()
                    .required("fullName", fullName, "Full name").maxLength("fullName", fullName, 120, "Full name")
                    .required("email", email, "Email").email("email", email)
                    .required("mobile", mobile, "Mobile number").mobile("mobile", mobile)
                    .required("district", district, "District").maxLength("district", district, 80, "District")
                    .maxLength("village", village, 120, "Village")
                    .maxLength("state", state, 80, "State")
                    .throwIfInvalid();
        }
    }
}
