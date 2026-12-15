package com.agriconnect.shared.domain;

/** A validation problem tied to one input field, shown next to that field in the UI. */
public record FieldError(String field, String message) {
}
