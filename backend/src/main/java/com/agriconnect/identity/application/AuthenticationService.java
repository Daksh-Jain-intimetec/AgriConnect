package com.agriconnect.identity.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.identity.domain.PasswordHasher;
import com.agriconnect.identity.domain.TokenIssuer;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.identity.domain.UserRepository;
import com.agriconnect.shared.domain.AuthenticationFailedException;
import com.agriconnect.shared.domain.Validator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthenticationService {

    static final String WRONG_CREDENTIALS = "The email/mobile or password is incorrect.";
    static final String ACCOUNT_INACTIVE = "This account is inactive. Please contact your procurement centre.";

    private final UserRepository users;
    private final PasswordHasher passwordHasher;
    private final TokenIssuer tokenIssuer;
    private final AuditRecorder audit;

    public AuthenticationService(UserRepository users, PasswordHasher passwordHasher, TokenIssuer tokenIssuer,
                                 AuditRecorder audit) {
        this.users = users;
        this.passwordHasher = passwordHasher;
        this.tokenIssuer = tokenIssuer;
        this.audit = audit;
    }

    @Transactional
    public LoginResult login(String login, String password) {
        new Validator()
                .required("login", login, "Email or mobile")
                .required("password", password, "Password")
                .throwIfInvalid();
        UserAccount user = users.findByLogin(login)
                .filter(candidate -> passwordHasher.matches(password, candidate.passwordHash()))
                .orElseThrow(() -> new AuthenticationFailedException(WRONG_CREDENTIALS));
        if (!user.isActive()) {
            throw new AuthenticationFailedException(ACCOUNT_INACTIVE);
        }
        audit.record(AuditEntry.of(user.id(), "LOGIN", "User", user.id()));
        return new LoginResult(tokenIssuer.issue(user), user);
    }

    /** Tokens are stateless; logging out is recorded and the website discards its token. */
    @Transactional
    public void logout(long userId) {
        audit.record(AuditEntry.of(userId, "LOGOUT", "User", userId));
    }

    public record LoginResult(TokenIssuer.IssuedToken token, UserAccount user) {
    }
}
