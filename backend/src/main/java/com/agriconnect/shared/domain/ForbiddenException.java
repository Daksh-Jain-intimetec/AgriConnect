package com.agriconnect.shared.domain;

/** The caller is authenticated but may not touch this record (wrong owner, centre or role). */
public final class ForbiddenException extends DomainException {

    public ForbiddenException(String message) {
        super("FORBIDDEN", message);
    }
}
