package com.agriconnect.shared.web;

import com.agriconnect.shared.domain.FieldError;
import java.time.Instant;
import java.util.List;

/** The one error payload every endpoint returns. */
public record ApiError(int status, String code, String message, List<FieldError> fieldErrors, Instant timestamp) {

    public static ApiError of(int status, String code, String message) {
        return new ApiError(status, code, message, List.of(), Instant.now());
    }
}
