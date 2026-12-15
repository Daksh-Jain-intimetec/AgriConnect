package com.agriconnect.shared.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Collects field errors fluently and throws once, so the user sees every problem in one round trip.
 */
public final class Validator {

    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern INDIAN_MOBILE = Pattern.compile("^[6-9]\\d{9}$");

    private final List<FieldError> errors = new ArrayList<>();

    public Validator required(String field, String value, String label) {
        if (value == null || value.isBlank()) {
            errors.add(new FieldError(field, label + " is required."));
        }
        return this;
    }

    public Validator required(String field, Object value, String label) {
        if (value == null) {
            errors.add(new FieldError(field, label + " is required."));
        }
        return this;
    }

    public Validator maxLength(String field, String value, int max, String label) {
        if (value != null && value.length() > max) {
            errors.add(new FieldError(field, label + " must be at most " + max + " characters."));
        }
        return this;
    }

    public Validator minLength(String field, String value, int min, String label) {
        if (value != null && !value.isBlank() && value.length() < min) {
            errors.add(new FieldError(field, label + " must be at least " + min + " characters."));
        }
        return this;
    }

    public Validator email(String field, String value) {
        if (value != null && !value.isBlank() && !EMAIL.matcher(value).matches()) {
            errors.add(new FieldError(field, "Enter a valid email address."));
        }
        return this;
    }

    public Validator mobile(String field, String value) {
        if (value != null && !value.isBlank() && !INDIAN_MOBILE.matcher(value).matches()) {
            errors.add(new FieldError(field, "Enter a 10-digit mobile number starting with 6-9."));
        }
        return this;
    }

    public Validator positive(String field, java.math.BigDecimal value, String label) {
        if (value != null && value.signum() <= 0) {
            errors.add(new FieldError(field, label + " must be greater than zero."));
        }
        return this;
    }

    public Validator check(boolean condition, String field, String message) {
        if (!condition) {
            errors.add(new FieldError(field, message));
        }
        return this;
    }

    public List<FieldError> errors() {
        return List.copyOf(errors);
    }

    public void throwIfInvalid() {
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }
}
