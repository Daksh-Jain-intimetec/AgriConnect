package com.agriconnect.otp.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.farmer.domain.FarmerProfile;
import com.agriconnect.farmer.domain.FarmerProfileRepository;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.identity.domain.UserRepository;
import com.agriconnect.otp.domain.OtpChallenge;
import com.agriconnect.otp.domain.OtpCodes;
import com.agriconnect.otp.domain.OtpPurpose;
import com.agriconnect.otp.domain.OtpRepository;
import com.agriconnect.otp.domain.OtpSender;
import com.agriconnect.settings.application.SettingsReader;
import com.agriconnect.settings.domain.SettingDefinition;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.ValidationException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.random.RandomGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * A farmer proves their mobile number by entering the six-digit code sent to it. Until then they cannot book.
 * Limits: one code per resend interval, five codes an hour, a few wrong entries per code, and codes expire.
 */
@Service
public class MobileVerificationService {

    static final int CODES_PER_HOUR = 5;
    private static final OtpPurpose PURPOSE = OtpPurpose.MOBILE_VERIFICATION;

    private final OtpRepository challenges;
    private final OtpCodes codes;
    private final OtpSender sender;
    private final FarmerProfileRepository farmers;
    private final UserRepository users;
    private final SettingsReader settings;
    private final AuditRecorder audit;
    private final RandomGenerator random;
    private final Clock clock;
    private final boolean showCode;

    public MobileVerificationService(OtpRepository challenges, OtpCodes codes, OtpSender sender,
                                     FarmerProfileRepository farmers, UserRepository users, SettingsReader settings,
                                     AuditRecorder audit, RandomGenerator random, Clock clock,
                                     @Value("${agriconnect.otp.show-code:false}") boolean showCode) {
        this.challenges = challenges;
        this.codes = codes;
        this.sender = sender;
        this.farmers = farmers;
        this.users = users;
        this.settings = settings;
        this.audit = audit;
        this.random = random;
        this.clock = clock;
        this.showCode = showCode;
    }

    @Transactional(readOnly = true)
    public Status status(AuthenticatedUser user) {
        Subject subject = subject(user);
        Instant now = clock.instant();
        Optional<OtpChallenge> latest = challenges.latest(user.userId(), PURPOSE)
                .filter(c -> c.consumedAt() == null && c.mobile().equals(subject.account().mobile()));
        Instant pendingUntil = latest.map(OtpChallenge::expiresAt).filter(now::isBefore).orElse(null);
        return new Status(subject.profile().isVerified(), OtpCodes.mask(subject.account().mobile()),
                subject.profile().mobileVerifiedAt(), pendingUntil, resendAt(latest, now), null);
    }

    @Transactional
    public Status send(AuthenticatedUser user) {
        Subject subject = subject(user);
        if (subject.profile().isVerified()) {
            throw new ConflictException("ALREADY_VERIFIED", "Your mobile number is already verified.");
        }
        Instant now = clock.instant();
        Optional<OtpChallenge> latest = challenges.latest(user.userId(), PURPOSE);
        Instant resendAt = resendAt(latest, now);
        if (resendAt != null) {
            long seconds = Math.max(1, Duration.between(now, resendAt).toSeconds());
            throw new ConflictException("OTP_RESEND_TOO_SOON",
                    "Please wait " + seconds + " seconds before asking for a new code.");
        }
        if (challenges.countIssuedSince(user.userId(), PURPOSE, now.minus(Duration.ofHours(1))) >= CODES_PER_HOUR) {
            throw new ConflictException("OTP_LIMIT_REACHED",
                    "Too many codes were requested. Try again in an hour.");
        }
        int validMinutes = settings.integer(SettingDefinition.OTP_EXPIRY_MINUTES, 5);
        String code = OtpCodes.generate(random);
        String mobile = subject.account().mobile();
        OtpChallenge saved = challenges.save(OtpChallenge.issue(user.userId(), PURPOSE, mobile,
                codes.hash(user.userId(), code), now, validMinutes));
        sender.send(mobile, code, validMinutes);
        audit.record(AuditEntry.of(user.userId(), "OTP_SENT", "User", user.userId())
                .withChange(null, Map.of("mobile", OtpCodes.mask(mobile))));
        return new Status(false, OtpCodes.mask(mobile), null, saved.expiresAt(),
                now.plusSeconds(resendSeconds()), showCode ? code : null);
    }

    /** Wrong entries are counted even though the request fails, so the transaction must not roll back for them. */
    @Transactional(noRollbackFor = ValidationException.class)
    public Status verify(AuthenticatedUser user, String code) {
        Subject subject = subject(user);
        if (subject.profile().isVerified()) {
            return status(user);
        }
        if (!OtpCodes.looksValid(code)) {
            throw ValidationException.single("code", "Enter the 6-digit code.");
        }
        Instant now = clock.instant();
        int maxAttempts = settings.integer(SettingDefinition.OTP_MAX_ATTEMPTS, 5);
        OtpChallenge challenge = challenges.latest(user.userId(), PURPOSE)
                .orElseThrow(() -> new ConflictException("OTP_NOT_SENT", "Ask for a code first."));
        switch (challenge.check(codes.hash(user.userId(), code), subject.account().mobile(), now, maxAttempts)) {
            case ACCEPTED -> {
                challenges.save(challenge.consume(now));
                farmers.save(subject.profile().mobileVerified(now));
                audit.record(AuditEntry.of(user.userId(), "MOBILE_VERIFIED", "FarmerProfile", subject.profile().id())
                        .withChange(Map.of("verificationStatus", subject.profile().verificationStatus().name()),
                                Map.of("verificationStatus", "VERIFIED")));
                return status(user);
            }
            case WRONG_CODE -> {
                OtpChallenge counted = challenges.save(challenge.failedAttempt());
                int left = counted.attemptsLeft(maxAttempts);
                throw ValidationException.single("code", left == 0
                        ? "That code is wrong. Ask for a new code."
                        : "That code is wrong. " + left + (left == 1 ? " try" : " tries") + " left.");
            }
            case EXPIRED -> throw new ConflictException("OTP_EXPIRED", "This code has expired. Ask for a new code.");
            case LOCKED -> throw new ConflictException("OTP_LOCKED", "Too many wrong entries. Ask for a new code.");
            case USED, NUMBER_CHANGED -> throw new ConflictException("OTP_NOT_SENT", "Ask for a new code.");
            default -> throw new IllegalStateException();
        }
    }

    private Instant resendAt(Optional<OtpChallenge> latest, Instant now) {
        return latest.map(c -> c.createdAt().plusSeconds(resendSeconds()))
                .filter(now::isBefore)
                .orElse(null);
    }

    private int resendSeconds() {
        return settings.integer(SettingDefinition.OTP_RESEND_SECONDS, 60);
    }

    private Subject subject(AuthenticatedUser user) {
        if (!user.hasRole(Role.FARMER)) {
            throw new ForbiddenException("Mobile verification is for farmers.");
        }
        UserAccount account = users.findById(user.userId())
                .orElseThrow(() -> new NotFoundException("User", user.userId()));
        FarmerProfile profile = farmers.findByUserId(user.userId())
                .orElseThrow(() -> new NotFoundException("Farmer profile for user", user.userId()));
        return new Subject(account, profile);
    }

    private record Subject(UserAccount account, FarmerProfile profile) {
    }

    /**
     * @param devCode the code itself, only when agriconnect.otp.show-code is on (local testing without SMS)
     */
    public record Status(boolean verified, String maskedMobile, Instant verifiedAt, Instant codeValidUntil,
                         Instant resendAvailableAt, String devCode) {
    }
}
