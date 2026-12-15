package com.agriconnect.shared.domain;

public final class NotFoundException extends DomainException {

    public NotFoundException(String entityName, Object id) {
        super("NOT_FOUND", entityName + " " + id + " was not found.");
    }
}
