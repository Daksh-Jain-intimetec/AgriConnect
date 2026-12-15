package com.agriconnect.identity.domain;

import com.agriconnect.shared.domain.Validator;

/** Minimum password rules applied at registration and reset. */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 72; // BCrypt ignores bytes beyond 72

    private PasswordPolicy() {
    }

    public static void apply(Validator validator, String field, String password) {
        validator.required(field, password, "Password")
                .minLength(field, password, MIN_LENGTH, "Password")
                .maxLength(field, password, MAX_LENGTH, "Password");
        if (password != null && password.length() >= MIN_LENGTH) {
            validator.check(containsLetterAndDigit(password), field,
                    "Password must contain at least one letter and one number.");
        }
    }

    private static boolean containsLetterAndDigit(String password) {
        return password.chars().anyMatch(Character::isLetter) && password.chars().anyMatch(Character::isDigit);
    }
}
