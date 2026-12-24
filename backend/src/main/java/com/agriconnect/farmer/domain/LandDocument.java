package com.agriconnect.farmer.domain;

import com.agriconnect.shared.domain.ValidationException;
import java.time.Instant;
import java.util.Arrays;
import java.util.Objects;

/** A file a farmer attaches to a land record: a PDF, JPEG or PNG of at most 5 MB. */
public record LandDocument(Long id, long landRecordId, String originalName, String contentType, long sizeBytes,
                           String storageKey, String sha256, long uploadedBy, Instant uploadedAt) {

    public static final long MAX_BYTES = 5L * 1024 * 1024;
    public static final int MAX_PER_RECORD = 5;
    private static final int NAME_MAX = 200;

    public LandDocument {
        Objects.requireNonNull(originalName);
        Objects.requireNonNull(contentType);
        Objects.requireNonNull(storageKey);
        Objects.requireNonNull(sha256);
        Objects.requireNonNull(uploadedAt);
    }

    /**
     * Works out the file type from its first bytes, not from its name or the browser's claim, so a renamed
     * executable or HTML file is refused.
     */
    public static String detectType(byte[] content) {
        if (content == null || content.length == 0) {
            throw ValidationException.single("file", "Choose a file to upload.");
        }
        if (content.length > MAX_BYTES) {
            throw ValidationException.single("file", "Files can be at most 5 MB.");
        }
        if (startsWith(content, new byte[] {'%', 'P', 'D', 'F', '-'})) {
            return "application/pdf";
        }
        if (startsWith(content, new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF})) {
            return "image/jpeg";
        }
        if (startsWith(content, new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'})) {
            return "image/png";
        }
        throw ValidationException.single("file", "Upload a PDF, JPG or PNG file.");
    }

    /** Keeps a display name only: no folders, no control characters, at most 200 characters. */
    public static String safeName(String original, String contentType) {
        String name = original == null ? "" : original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}\"<>]", "").trim();
        if (name.isEmpty()) {
            name = "document" + extension(contentType);
        }
        return name.length() > NAME_MAX ? name.substring(name.length() - NAME_MAX) : name;
    }

    public static String extension(String contentType) {
        return switch (contentType) {
            case "application/pdf" -> ".pdf";
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            default -> throw new IllegalArgumentException(contentType);
        };
    }

    private static boolean startsWith(byte[] content, byte[] prefix) {
        return content.length >= prefix.length && Arrays.equals(content, 0, prefix.length, prefix, 0, prefix.length);
    }
}
