package com.agriconnect.farmer.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropRepository;
import com.agriconnect.farmer.domain.DeclaredCrop;
import com.agriconnect.farmer.domain.DeclaredCropRepository;
import com.agriconnect.farmer.domain.FarmerProfile;
import com.agriconnect.farmer.domain.FarmerProfileRepository;
import com.agriconnect.farmer.domain.Season;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.identity.domain.UserRepository;
import com.agriconnect.location.application.LocationService;
import com.agriconnect.location.domain.LocationRef;
import com.agriconnect.location.domain.LocationSelection;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.shared.domain.Validator;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Self-service profile and crop records. The farmer is always taken from the token, never the request. */
@Service
public class FarmerProfileService {

    private final UserRepository users;
    private final FarmerProfileRepository profiles;
    private final DeclaredCropRepository declaredCrops;
    private final CropRepository crops;
    private final LocationService locations;
    private final FarmerOnboardingService onboarding;
    private final AuditRecorder audit;

    public FarmerProfileService(UserRepository users, FarmerProfileRepository profiles,
                                DeclaredCropRepository declaredCrops, CropRepository crops, LocationService locations,
                                FarmerOnboardingService onboarding, AuditRecorder audit) {
        this.users = users;
        this.profiles = profiles;
        this.declaredCrops = declaredCrops;
        this.crops = crops;
        this.locations = locations;
        this.onboarding = onboarding;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public ProfileDetails profile(AuthenticatedUser farmer) {
        FarmerProfile profile = profileOf(farmer);
        return new ProfileDetails(account(farmer), profile, onboarding.of(profile));
    }

    /** A new mobile number has to be verified again before the farmer can book. */
    @Transactional
    public ProfileDetails updateProfile(AuthenticatedUser farmer, ProfileUpdate update) {
        update.validate();
        LocationRef location = locations.resolve(update.location(), true);
        UserAccount account = account(farmer);
        FarmerProfile profile = profileOf(farmer);
        rejectContactClash(users, account, update.email(), update.mobile());
        boolean mobileChanged = !update.mobile().trim().equals(account.mobile());
        UserAccount savedAccount = users.save(account.withContactDetails(update.fullName(), update.email(),
                update.mobile()));
        FarmerProfile changed = profile.withLocation(location);
        FarmerProfile savedProfile = profiles.save(mobileChanged ? changed.mobileChanged() : changed);
        audit.record(AuditEntry.of(farmer.userId(), "PROFILE_UPDATED", "FarmerProfile", profile.id())
                .withChange(snapshot(account, profile), snapshot(savedAccount, savedProfile)));
        return new ProfileDetails(savedAccount, savedProfile, onboarding.of(savedProfile));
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

    /** Shared with the admin user editor: email and mobile stay unique across all accounts. */
    static void rejectContactClash(UserRepository users, UserAccount account, String email, String mobile) {
        Validator validator = new Validator();
        if (!UserAccount.normaliseEmail(email).equals(account.email())) {
            validator.check(!users.existsByEmail(email), "email", "This email is used by another account.");
        }
        if (!mobile.trim().equals(account.mobile())) {
            validator.check(!users.existsByMobile(mobile), "mobile", "This mobile number is used by another account.");
        }
        validator.throwIfInvalid();
    }

    static Map<String, Object> snapshot(UserAccount account, FarmerProfile profile) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("fullName", account.fullName());
        values.put("email", account.email());
        values.put("mobile", account.mobile());
        values.put("place", profile.location().label());
        values.put("verificationStatus", profile.verificationStatus().name());
        return values;
    }

    public record ProfileDetails(UserAccount account, FarmerProfile profile,
                                 com.agriconnect.farmer.domain.Onboarding onboarding) {
    }

    public record ProfileUpdate(String fullName, String email, String mobile, LocationSelection location) {

        void validate() {
            new Validator()
                    .required("fullName", fullName, "Full name").maxLength("fullName", fullName, 120, "Full name")
                    .required("email", email, "Email").email("email", email)
                    .required("mobile", mobile, "Mobile number").mobile("mobile", mobile)
                    .throwIfInvalid();
        }
    }
}
