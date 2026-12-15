package com.agriconnect.identity.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.PasswordHasher;
import com.agriconnect.identity.domain.PasswordPolicy;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.identity.domain.UserRepository;
import com.agriconnect.identity.domain.UserSearch;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.domain.Validator;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserAdministrationService {

    private static final String TEMP_PASSWORD_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private static final int TEMP_PASSWORD_LENGTH = 12;

    private final UserRepository users;
    private final PasswordHasher passwordHasher;
    private final AuditRecorder audit;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public UserAdministrationService(UserRepository users, PasswordHasher passwordHasher, AuditRecorder audit,
                                     Clock clock) {
        this.users = users;
        this.passwordHasher = passwordHasher;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Page<UserAccount> search(UserSearch search, PageRequest pageRequest) {
        return users.search(search, pageRequest);
    }

    @Transactional
    public UserAccount createStaff(AuthenticatedUser admin, NewStaffUser request) {
        validateNewStaff(request);
        UserAccount created = users.save(UserAccount.register(request.fullName(), request.email(), request.mobile(),
                passwordHasher.hash(request.password()), Set.of(request.role()), Instant.now(clock)));
        audit.record(AuditEntry.of(admin.userId(), "USER_CREATED", "User", created.id())
                .withChange(null, Map.of("roles", created.roles().toString(), "email", created.email())));
        return created;
    }

    @Transactional
    public UserAccount changeStatus(AuthenticatedUser admin, long userId, boolean active, String reason) {
        if (admin.userId() == userId && !active) {
            throw new ConflictException("SELF_DEACTIVATION", "You cannot deactivate your own account.");
        }
        UserAccount before = load(userId);
        UserAccount after = users.save(active ? before.activate() : before.deactivate());
        audit.record(AuditEntry.of(admin.userId(), active ? "USER_ACTIVATED" : "USER_DEACTIVATED", "User", userId)
                .withChange(Map.of("status", before.status().name()), Map.of("status", after.status().name()))
                .withReason(reason));
        return after;
    }

    @Transactional
    public UserAccount assignRoles(AuthenticatedUser admin, long userId, Set<Role> roles) {
        if (admin.userId() == userId && !roles.contains(Role.ADMIN)) {
            throw new ConflictException("SELF_DEMOTION", "You cannot remove your own admin role.");
        }
        UserAccount before = load(userId);
        UserAccount after = users.save(before.assignRoles(roles));
        audit.record(AuditEntry.of(admin.userId(), "ROLES_CHANGED", "User", userId)
                .withChange(Map.of("roles", before.roles().toString()), Map.of("roles", after.roles().toString())));
        return after;
    }

    /** Returns a one-time temporary password for the admin to pass on. It is never stored or logged in plain text. */
    @Transactional
    public String resetPassword(AuthenticatedUser admin, long userId) {
        UserAccount user = load(userId);
        String temporary = generateTemporaryPassword();
        users.save(user.withPasswordHash(passwordHasher.hash(temporary)));
        audit.record(AuditEntry.of(admin.userId(), "PASSWORD_RESET", "User", userId));
        return temporary;
    }

    private void validateNewStaff(NewStaffUser request) {
        Validator validator = new Validator()
                .required("fullName", request.fullName(), "Full name")
                .maxLength("fullName", request.fullName(), 120, "Full name")
                .required("email", request.email(), "Email").email("email", request.email())
                .required("mobile", request.mobile(), "Mobile number").mobile("mobile", request.mobile())
                .required("role", request.role(), "Role");
        PasswordPolicy.apply(validator, "password", request.password());
        if (request.role() == Role.FARMER) {
            validator.check(false, "role", "Farmers register themselves through the website.");
        }
        validator.throwIfInvalid();
        if (users.existsByEmail(request.email())) {
            throw new ConflictException("EMAIL_TAKEN", "An account with this email already exists.");
        }
        if (users.existsByMobile(request.mobile())) {
            throw new ConflictException("MOBILE_TAKEN", "An account with this mobile number already exists.");
        }
    }

    private String generateTemporaryPassword() {
        StringBuilder password = new StringBuilder(TEMP_PASSWORD_LENGTH);
        for (int i = 0; i < TEMP_PASSWORD_LENGTH - 1; i++) {
            password.append(TEMP_PASSWORD_ALPHABET.charAt(random.nextInt(TEMP_PASSWORD_ALPHABET.length())));
        }
        password.append(random.nextInt(10)); // guarantees the letter-and-digit policy
        return password.toString();
    }

    private UserAccount load(long userId) {
        return users.findById(userId).orElseThrow(() -> new NotFoundException("User", userId));
    }

    public record NewStaffUser(String fullName, String email, String mobile, String password, Role role) {
    }
}
