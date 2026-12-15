package com.agriconnect.shared.domain;

import java.util.List;

public final class ValidationException extends DomainException {

    private final List<FieldError> fieldErrors;

    public ValidationException(List<FieldError> fieldErrors) {
        super("VALIDATION_FAILED", "Some fields need attention.");
        this.fieldErrors = List.copyOf(fieldErrors);
    }

    public static ValidationException single(String field, String message) {
        return new ValidationException(List.of(new FieldError(field, message)));
    }

    public List<FieldError> fieldErrors() {
        return fieldErrors;
    }
}
