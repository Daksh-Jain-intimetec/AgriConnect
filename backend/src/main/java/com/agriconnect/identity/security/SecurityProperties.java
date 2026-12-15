package com.agriconnect.identity.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param jwtSecret     HMAC key, at least 32 bytes. Supplied through the AGRICONNECT_JWT_SECRET environment variable.
 * @param tokenLifetime how long an access token stays valid
 * @param allowedOrigin the website origin allowed to call the API from a browser
 */
@ConfigurationProperties(prefix = "agriconnect.security")
public record SecurityProperties(String jwtSecret, Duration tokenLifetime, String allowedOrigin) {

    private static final int MIN_SECRET_BYTES = 32;

    public SecurityProperties {
        if (jwtSecret == null || jwtSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "AGRICONNECT_JWT_SECRET must be set to a value of at least " + MIN_SECRET_BYTES + " characters.");
        }
        if (tokenLifetime == null) {
            tokenLifetime = Duration.ofHours(1);
        }
    }
}
