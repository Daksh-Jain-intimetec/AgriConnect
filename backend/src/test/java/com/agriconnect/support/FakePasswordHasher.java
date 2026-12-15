package com.agriconnect.support;

import com.agriconnect.identity.domain.PasswordHasher;

/** Reversible on purpose so tests can assert on it; never used outside tests. */
public class FakePasswordHasher implements PasswordHasher {

    @Override
    public String hash(String rawPassword) {
        return "hashed:" + rawPassword;
    }

    @Override
    public boolean matches(String rawPassword, String hash) {
        return hash.equals(hash(rawPassword));
    }
}
