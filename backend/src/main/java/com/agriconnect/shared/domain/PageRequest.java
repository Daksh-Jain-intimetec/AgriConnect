package com.agriconnect.shared.domain;

/** Zero-based page request with bounds enforced at construction. */
public record PageRequest(int page, int size) {

    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    public PageRequest {
        if (page < 0) {
            throw ValidationException.single("page", "Page must be zero or more.");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw ValidationException.single("size", "Page size must be between 1 and " + MAX_SIZE + ".");
        }
    }

    public static PageRequest of(Integer page, Integer size) {
        return new PageRequest(page == null ? 0 : page, size == null ? DEFAULT_SIZE : size);
    }
}
