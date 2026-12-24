package com.agriconnect.farmer.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.farmer.application.LandRecordService.LandWithDocuments;
import com.agriconnect.farmer.domain.FarmerProfile;
import com.agriconnect.farmer.domain.FarmerProfileRepository;
import com.agriconnect.farmer.domain.Onboarding;
import com.agriconnect.farmer.domain.VerificationStatus;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.identity.domain.UserRepository;
import com.agriconnect.location.application.LocationService;
import com.agriconnect.location.domain.LocationSelection;
import com.agriconnect.notification.domain.NotificationCategory;
import com.agriconnect.notification.domain.Notifier;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.Validator;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The admin's full view and edit of one user: name, email and mobile for anyone; for farmers also the place and
 * the verification status. Roles, status and passwords keep their own endpoints. Every change is audited.
 */
@Service
public class AdminUserEditService {

    private final UserRepository users;
    private final FarmerProfileRepository profiles;
    private final LocationService locations;
    private final FarmerOnboardingService onboarding;
    private final LandVerificationService landVerification;
    private final Notifier notifier;
    private final AuditRecorder audit;
    private final Clock clock;

    public AdminUserEditService(UserRepository users, FarmerProfileRepository profiles, LocationService locations,
                                FarmerOnboardingService onboarding, LandVerificationService landVerification,
                                Notifier notifier, AuditRecorder audit, Clock clock) {
        this.users = users;
        this.profiles = profiles;
        this.locations = locations;
        this.onboarding = onboarding;
        this.landVerification = landVerification;
        this.notifier = notifier;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public UserDetails get(AuthenticatedUser admin, long userId) {
        requireAdmin(admin);
        UserAccount account = load(userId);
        Optional<FarmerProfile> profile = profiles.findByUserId(userId);
        return new UserDetails(account, profile.orElse(null), profile.map(onboarding::of).orElse(null),
                profile.map(p -> landVerification.forFarmer(admin, p.id())).orElse(List.of()));
    }

    @Transactional
    public UserDetails update(AuthenticatedUser admin, long userId, UserEdit edit) {
        requireAdmin(admin);
        new Validator()
                .required("fullName", edit.fullName(), "Full name").maxLength("fullName", edit.fullName(), 120,
                        "Full name")
                .required("email", edit.email(), "Email").email("email", edit.email())
                .required("mobile", edit.mobile(), "Mobile number").mobile("mobile", edit.mobile())
                .throwIfInvalid();
        UserAccount before = load(userId);
        Optional<FarmerProfile> profile = profiles.findByUserId(userId);
        FarmerProfileService.rejectContactClash(users, before, edit.email(), edit.mobile());
        boolean mobileChanged = !edit.mobile().trim().equals(before.mobile());
        UserAccount after = users.save(before.withContactDetails(edit.fullName(), edit.email(), edit.mobile()));

        Map<String, Object> beforeValues = new LinkedHashMap<>();
        Map<String, Object> afterValues = new LinkedHashMap<>();
        beforeValues.put("fullName", before.fullName());
        beforeValues.put("email", before.email());
        beforeValues.put("mobile", before.mobile());
        afterValues.put("fullName", after.fullName());
        afterValues.put("email", after.email());
        afterValues.put("mobile", after.mobile());

        if (profile.isPresent()) {
            FarmerProfile p = profile.get();
            FarmerProfile changed = p.withLocation(locations.resolve(edit.location(), true));
            if (mobileChanged) {
                changed = changed.mobileChanged();
            }
            if (edit.verificationStatus() != null && edit.verificationStatus() != changed.verificationStatus()) {
                changed = changed.withVerificationStatus(edit.verificationStatus(), clock.instant());
            }
            FarmerProfile saved = profiles.save(changed);
            beforeValues.put("place", p.location().label());
            beforeValues.put("verificationStatus", p.verificationStatus().name());
            afterValues.put("place", saved.location().label());
            afterValues.put("verificationStatus", saved.verificationStatus().name());
            if (saved.verificationStatus() != p.verificationStatus()) {
                notifyFarmer(saved);
            }
        }
        audit.record(AuditEntry.of(admin.userId(), "USER_DETAILS_EDITED", "User", userId)
                .withChange(beforeValues, afterValues).withReason(edit.reason()));
        return get(admin, userId);
    }

    private void notifyFarmer(FarmerProfile profile) {
        String body = switch (profile.verificationStatus()) {
            case VERIFIED -> "Your account has been verified by the AgriConnect office.";
            case REJECTED -> "Your account was not approved. Please contact the procurement office.";
            case PENDING -> "Please verify your mobile number again with a one-time password.";
        };
        notifier.toUser(profile.userId(), NotificationCategory.VERIFICATION, "Account verification updated", body,
                "/farmer/profile");
    }

    private UserAccount load(long userId) {
        return users.findById(userId).orElseThrow(() -> new NotFoundException("User", userId));
    }

    private static void requireAdmin(AuthenticatedUser user) {
        if (!user.isAdmin()) {
            throw new ForbiddenException("Only admins edit users.");
        }
    }

    public record UserEdit(String fullName, String email, String mobile, LocationSelection location,
                           VerificationStatus verificationStatus, String reason) {
    }

    public record UserDetails(UserAccount account, FarmerProfile profile, Onboarding onboarding,
                              List<LandWithDocuments> lands) {
    }
}
