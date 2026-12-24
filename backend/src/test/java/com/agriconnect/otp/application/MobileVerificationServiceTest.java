package com.agriconnect.otp.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agriconnect.farmer.domain.FarmerProfile;
import com.agriconnect.farmer.domain.VerificationStatus;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.otp.domain.OtpCodes;
import com.agriconnect.settings.application.SettingsReader;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.support.InMemoryFarmerProfileRepository;
import com.agriconnect.support.InMemoryOtpRepository;
import com.agriconnect.support.InMemorySettingsRepository;
import com.agriconnect.support.InMemoryUserRepository;
import com.agriconnect.support.MutableClock;
import com.agriconnect.support.RecordingAuditRecorder;
import com.agriconnect.support.TestPlaces;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MobileVerificationServiceTest {

    private final MutableClock clock = new MutableClock(LocalDateTime.of(2026, 12, 9, 9, 0));
    private final InMemoryOtpRepository otps = new InMemoryOtpRepository();
    private final InMemoryFarmerProfileRepository farmers = new InMemoryFarmerProfileRepository();
    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final RecordingAuditRecorder audit = new RecordingAuditRecorder();
    private final List<String> sms = new ArrayList<>();
    private final InMemorySettingsRepository settings = new InMemorySettingsRepository()
            .with("otp.expiry-minutes", "5").with("otp.max-attempts", "3").with("otp.resend-seconds", "60");

    private MobileVerificationService service(boolean showCode) {
        return new MobileVerificationService(otps, new OtpCodes("s".repeat(32).getBytes(StandardCharsets.UTF_8)),
                (mobile, code, minutes) -> sms.add(mobile + ":" + code), farmers, users, new SettingsReader(settings),
                audit, new SplittableRandom(5), clock, showCode);
    }

    private AuthenticatedUser farmer;

    @BeforeEach
    void setUp() {
        UserAccount account = users.save(UserAccount.register("Lakshmi", "lakshmi@example.test", "9876543210",
                "hashed:x", Set.of(Role.FARMER), clock.instant()));
        farmers.save(FarmerProfile.newlyRegistered(account.id(), "KIS-00001", TestPlaces.NANDYAL));
        farmer = new AuthenticatedUser(account.id(), "Lakshmi", Set.of(Role.FARMER));
    }

    private String lastCode() {
        String last = sms.getLast();
        return last.substring(last.indexOf(':') + 1);
    }

    @Test
    void theRightCodeVerifiesTheMobileOnce() {
        var service = service(false);
        var sent = service.send(farmer);
        assertNull(sent.devCode());
        assertEquals("98******10", sent.maskedMobile());

        var status = service.verify(farmer, lastCode());

        assertTrue(status.verified());
        assertEquals(VerificationStatus.VERIFIED, farmers.findByUserId(farmer.userId()).orElseThrow()
                .verificationStatus());
        assertNotNull(otps.all().getFirst().consumedAt());
        assertEquals(List.of("OTP_SENT", "MOBILE_VERIFIED"), audit.actions());
        assertThrows(ConflictException.class, () -> service.send(farmer));
    }

    @Test
    void wrongEntriesAreCountedAndLockTheCode() {
        var service = service(true);
        String code = service.send(farmer).devCode();
        String wrong = code.equals("000000") ? "111111" : "000000";

        var first = assertThrows(ValidationException.class, () -> service.verify(farmer, wrong));
        assertTrue(first.fieldErrors().getFirst().message().contains("2 tries left"));
        assertThrows(ValidationException.class, () -> service.verify(farmer, wrong));
        assertThrows(ValidationException.class, () -> service.verify(farmer, wrong));

        var locked = assertThrows(ConflictException.class, () -> service.verify(farmer, code));
        assertEquals("OTP_LOCKED", locked.code());
        assertEquals(3, otps.all().getFirst().attempts());
    }

    @Test
    void aCodeExpires() {
        var service = service(true);
        String code = service.send(farmer).devCode();
        clock.advance(Duration.ofMinutes(5));

        assertEquals("OTP_EXPIRED", assertThrows(ConflictException.class, () -> service.verify(farmer, code)).code());
    }

    @Test
    void resendingWaitsAndIsCappedPerHour() {
        var service = service(false);
        service.send(farmer);
        assertEquals("OTP_RESEND_TOO_SOON", assertThrows(ConflictException.class, () -> service.send(farmer)).code());
        for (int i = 0; i < 4; i++) {
            clock.advance(Duration.ofSeconds(61));
            service.send(farmer);
        }
        clock.advance(Duration.ofSeconds(61));

        assertEquals("OTP_LIMIT_REACHED", assertThrows(ConflictException.class, () -> service.send(farmer)).code());
        assertEquals(5, sms.size());
    }

    @Test
    void onlyTheNewestCodeCounts() {
        var service = service(true);
        String first = service.send(farmer).devCode();
        clock.advance(Duration.ofSeconds(61));
        String second = service.send(farmer).devCode();

        if (!first.equals(second)) {
            assertThrows(ValidationException.class, () -> service.verify(farmer, first));
        }
        assertTrue(service.verify(farmer, second).verified());
    }

    @Test
    void aCodeSentToAnOldNumberDoesNotVerifyANewOne() {
        var service = service(true);
        String code = service.send(farmer).devCode();
        users.save(users.findById(farmer.userId()).orElseThrow()
                .withContactDetails("Lakshmi", "lakshmi@example.test", "9876500000"));

        assertEquals("OTP_NOT_SENT", assertThrows(ConflictException.class, () -> service.verify(farmer, code)).code());
    }

    @Test
    void staffCannotUseFarmerVerification() {
        var officer = new AuthenticatedUser(99L, "Arjun", Set.of(Role.PROCUREMENT_OFFICER));
        assertThrows(ForbiddenException.class, () -> service(false).send(officer));
    }
}
