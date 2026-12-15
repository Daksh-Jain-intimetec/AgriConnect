package com.agriconnect.identity.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.TokenIssuer;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.shared.domain.AuthenticationFailedException;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.support.FakePasswordHasher;
import com.agriconnect.support.InMemoryUserRepository;
import com.agriconnect.support.RecordingAuditRecorder;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuthenticationServiceTest {

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final FakePasswordHasher hasher = new FakePasswordHasher();
    private final RecordingAuditRecorder audit = new RecordingAuditRecorder();
    private final TokenIssuer tokens = user -> new TokenIssuer.IssuedToken("token-for-" + user.id(), Instant.EPOCH);
    private final AuthenticationService service = new AuthenticationService(users, hasher, tokens, audit);

    @BeforeEach
    void registerFarmer() {
        users.save(UserAccount.register("Ravi", "ravi@example.com", "9876543210", hasher.hash("secret123"),
                Set.of(Role.FARMER), Instant.EPOCH));
    }

    @Test
    void aFarmerCanLogInWithEmail() {
        var result = service.login("RAVI@example.com", "secret123");

        assertEquals("token-for-1", result.token().value());
        assertEquals(List.of("LOGIN"), audit.actions());
    }

    @Test
    void aFarmerCanLogInWithMobileNumber() {
        assertEquals("token-for-1", service.login("9876543210", "secret123").token().value());
    }

    @Test
    void aWrongPasswordGivesTheSameMessageAsAnUnknownUser() {
        var wrongPassword = assertThrows(AuthenticationFailedException.class,
                () -> service.login("ravi@example.com", "wrong"));
        var unknownUser = assertThrows(AuthenticationFailedException.class,
                () -> service.login("nobody@example.com", "secret123"));

        assertEquals(wrongPassword.getMessage(), unknownUser.getMessage());
    }

    @Test
    void anInactiveAccountCannotLogIn() {
        users.save(users.findById(1).orElseThrow().deactivate());

        var ex = assertThrows(AuthenticationFailedException.class, () -> service.login("ravi@example.com", "secret123"));

        assertEquals(AuthenticationService.ACCOUNT_INACTIVE, ex.getMessage());
    }

    @Test
    void missingFieldsAreReportedAsValidationErrors() {
        assertThrows(ValidationException.class, () -> service.login("", ""));
    }
}
