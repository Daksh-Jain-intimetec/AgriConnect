package com.agriconnect.identity.application;

import com.agriconnect.identity.domain.PasswordHasher;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.identity.domain.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates the first administrator from environment variables when no admin exists yet,
 * so no credential ever lives in source control or a migration.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserRepository users;
    private final PasswordHasher passwordHasher;
    private final Clock clock;
    private final String email;
    private final String mobile;
    private final String password;

    public AdminBootstrap(UserRepository users, PasswordHasher passwordHasher, Clock clock,
                          @Value("${agriconnect.bootstrap-admin.email:}") String email,
                          @Value("${agriconnect.bootstrap-admin.mobile:}") String mobile,
                          @Value("${agriconnect.bootstrap-admin.password:}") String password) {
        this.users = users;
        this.passwordHasher = passwordHasher;
        this.clock = clock;
        this.email = email;
        this.mobile = mobile;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.existsWithRole(Role.ADMIN)) {
            return;
        }
        if (email.isBlank() || mobile.isBlank() || password.isBlank()) {
            log.warn("No admin account exists. Set AGRICONNECT_ADMIN_EMAIL, AGRICONNECT_ADMIN_MOBILE and "
                    + "AGRICONNECT_ADMIN_PASSWORD and restart to create one.");
            return;
        }
        users.save(UserAccount.register("System Administrator", email, mobile, passwordHasher.hash(password),
                Set.of(Role.ADMIN), Instant.now(clock)));
        log.info("Created the first administrator account for {}", email);
    }
}
