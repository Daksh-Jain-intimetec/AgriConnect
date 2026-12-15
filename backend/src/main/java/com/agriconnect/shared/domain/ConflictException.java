package com.agriconnect.shared.domain;

/** The request is valid but clashes with the current state, such as a duplicate or a disallowed transition. */
public final class ConflictException extends DomainException {

    public ConflictException(String code, String message) {
        super(code, message);
    }
}
