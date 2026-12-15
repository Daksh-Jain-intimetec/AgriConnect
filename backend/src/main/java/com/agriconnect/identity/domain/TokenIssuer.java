package com.agriconnect.identity.domain;

import java.time.Instant;

public interface TokenIssuer {

    IssuedToken issue(UserAccount user);

    record IssuedToken(String value, Instant expiresAt) {
    }
}
