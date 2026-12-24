package com.agriconnect.farmer.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.farmer.domain.FarmerCode;
import com.agriconnect.farmer.domain.FarmerProfile;
import com.agriconnect.farmer.domain.FarmerProfileRepository;
import com.agriconnect.farmer.domain.FarmerRegistration;
import com.agriconnect.identity.domain.PasswordHasher;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.identity.domain.UserRepository;
import com.agriconnect.location.application.LocationService;
import com.agriconnect.location.domain.LocationRef;
import com.agriconnect.shared.domain.CodeSequence;
import com.agriconnect.shared.domain.FieldError;
import com.agriconnect.shared.domain.ValidationException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FarmerRegistrationService {

    private final UserRepository users;
    private final FarmerProfileRepository profiles;
    private final PasswordHasher passwordHasher;
    private final LocationService locations;
    private final CodeSequence codes;
    private final AuditRecorder audit;
    private final Clock clock;

    public FarmerRegistrationService(UserRepository users, FarmerProfileRepository profiles,
                                     PasswordHasher passwordHasher, LocationService locations, CodeSequence codes,
                                     AuditRecorder audit, Clock clock) {
        this.users = users;
        this.profiles = profiles;
        this.passwordHasher = passwordHasher;
        this.locations = locations;
        this.codes = codes;
        this.audit = audit;
        this.clock = clock;
    }

    /**
     * Creates the user account and farmer profile together; neither exists without the other. The farmer gets the
     * next KIS- code and starts unverified until they enter the one-time password sent to their mobile.
     */
    @Transactional
    public Registered register(FarmerRegistration registration) {
        registration.validate();
        LocationRef location = locations.resolve(registration.location(), true);
        rejectDuplicates(registration);
        UserAccount user = users.save(UserAccount.register(registration.fullName(), registration.email(),
                registration.mobile(), passwordHasher.hash(registration.password()), Set.of(Role.FARMER),
                Instant.now(clock)));
        String farmerCode = FarmerCode.of(codes.next(CodeSequence.FARMER));
        FarmerProfile profile = profiles.save(FarmerProfile.newlyRegistered(user.id(), farmerCode, location));
        audit.record(AuditEntry.of(user.id(), "FARMER_REGISTERED", "FarmerProfile", profile.id())
                .withChange(null, Map.of("farmerCode", farmerCode, "district", profile.district(),
                        "verificationStatus", profile.verificationStatus().name())));
        return new Registered(user, profile);
    }

    public record Registered(UserAccount user, FarmerProfile profile) {
    }

    private void rejectDuplicates(FarmerRegistration registration) {
        List<FieldError> errors = new ArrayList<>();
        if (users.existsByEmail(registration.email())) {
            errors.add(new FieldError("email", "An account with this email already exists."));
        }
        if (users.existsByMobile(registration.mobile())) {
            errors.add(new FieldError("mobile", "An account with this mobile number already exists."));
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }
}
