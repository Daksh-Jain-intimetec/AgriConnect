package com.agriconnect.shared.domain;

/** Base type for business-rule violations. Each subtype maps to one HTTP status at the web edge. */
public abstract class DomainException extends RuntimeException {

    private final String code;

    protected DomainException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
