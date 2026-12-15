package com.agriconnect.shared.domain;

/** Credentials or session are missing, wrong or no longer valid. Maps to HTTP 401. */
public final class AuthenticationFailedException extends DomainException {

    public AuthenticationFailedException(String message) {
        super("AUTHENTICATION_FAILED", message);
    }
}
