package com.agriconnect.location.domain;

import com.agriconnect.shared.domain.Validator;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Name rules shared by states, districts and villages. */
public final class Places {

    public static final int STATE_MAX = 80;
    public static final int DISTRICT_MAX = 80;
    public static final int VILLAGE_MAX = 120;
    public static final int BULK_MAX = 2000;

    private Places() {
    }

    /** Trims and collapses inner spaces, so "  Nandyal   Rural " and "Nandyal Rural" are one village. */
    public static String cleanName(String raw, String field, String label, int max) {
        String cleaned = raw == null ? null : raw.trim().replaceAll("\\s+", " ");
        new Validator()
                .required(field, cleaned, label)
                .maxLength(field, cleaned, max, label)
                .check(cleaned == null || cleaned.isEmpty() || !cleaned.matches(".*[<>\"].*"), field,
                        label + " cannot contain < > or \".")
                .throwIfInvalid();
        return cleaned;
    }

    /**
     * Splits pasted text into village names: one per line or comma-separated. Blank entries and repeats (ignoring
     * case) are dropped; the first spelling is kept.
     */
    public static List<String> splitNames(String text) {
        if (text == null) {
            return List.of();
        }
        Map<String, String> unique = new LinkedHashMap<>();
        for (String part : text.split("[\\r\\n,]+")) {
            String cleaned = part.trim().replaceAll("\\s+", " ");
            if (!cleaned.isEmpty()) {
                unique.putIfAbsent(cleaned.toLowerCase(Locale.ROOT), cleaned);
            }
        }
        return new ArrayList<>(unique.values());
    }
}
