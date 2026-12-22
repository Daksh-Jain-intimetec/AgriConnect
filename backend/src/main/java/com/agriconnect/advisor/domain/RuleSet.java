package com.agriconnect.advisor.domain;

import com.agriconnect.shared.domain.Validator;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A versioned set of advisor rules for one crop (requirements 10.2, table readiness_rule_sets). Versions are never
 * edited: a change is a new version, and rolling back means activating an earlier one. Every assessment records
 * the version it used (FR-13.9).
 */
public record RuleSet(Long id, long cropId, int version, BigDecimal moistureMin, BigDecimal moistureMax,
                      BigDecimal moistureZeroLimit, int freshDays, int staleDays, int maxDaysSinceHarvest,
                      Weights weights, Map<String, BigDecimal> storageMapping, int minEvidenceSamples,
                      int likelyThreshold, int unlikelyThreshold, int waitMediumMinutes, int waitHighMinutes,
                      BigDecimal penaltyMedium, BigDecimal penaltyHigh, String notes, boolean active, Long createdBy,
                      Instant createdAt, Instant activatedAt) {

    public static final int MAX_STORAGE_CATEGORIES = 10;
    public static final int MAX_CATEGORY_LENGTH = 30;
    public static final int MAX_DAYS_LIMIT = 3650;
    public static final int MAX_WAIT_MINUTES = 600;
    public static final int MAX_MIN_SAMPLES = 10_000;
    public static final int MAX_NOTES = 300;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    public RuleSet {
        storageMapping = Collections.unmodifiableMap(new LinkedHashMap<>(storageMapping));
    }

    public static RuleSet draft(long cropId, int version, RuleSetTerms t, long createdBy, Instant now) {
        validate(t);
        Map<String, BigDecimal> storage = new LinkedHashMap<>();
        t.storageMapping().forEach((k, v) -> storage.put(k.trim(), v));
        String notes = t.notes() == null || t.notes().isBlank() ? null : t.notes().trim();
        return new RuleSet(null, cropId, version, t.moistureMin(), t.moistureMax(), t.moistureZeroLimit(), t.freshDays(),
                t.staleDays(), t.maxDaysSinceHarvest(), new Weights(t.weightMoisture(), t.weightFreshness(),
                t.weightStorage(), t.weightEvidence()), storage, t.minEvidenceSamples(), t.likelyThreshold(),
                t.unlikelyThreshold(), t.waitMediumMinutes(), t.waitHighMinutes(), t.penaltyMedium(), t.penaltyHigh(),
                notes, false, createdBy, now, null);
    }

    /** The best storage category, used to suggest an improvement. */
    public String bestStorage() {
        return storageMapping.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
    }

    public RuleSetTerms terms() {
        return new RuleSetTerms(moistureMin, moistureMax, moistureZeroLimit, freshDays, staleDays, maxDaysSinceHarvest,
                weights.moisture(), weights.freshness(), weights.storage(), weights.evidence(), storageMapping,
                minEvidenceSamples, likelyThreshold, unlikelyThreshold, waitMediumMinutes, waitHighMinutes,
                penaltyMedium, penaltyHigh, notes);
    }

    private static void validate(RuleSetTerms t) {
        Validator v = new Validator();
        percent(v, "moistureMin", t.moistureMin(), "Lowest target moisture");
        percent(v, "moistureMax", t.moistureMax(), "Highest target moisture");
        percent(v, "moistureZeroLimit", t.moistureZeroLimit(), "Moisture at which the factor reaches zero");
        if (t.moistureMin() != null && t.moistureMax() != null) {
            v.check(t.moistureMin().compareTo(t.moistureMax()) < 0, "moistureMax",
                    "The highest target must be above the lowest target.");
        }
        if (t.moistureMax() != null && t.moistureZeroLimit() != null) {
            v.check(t.moistureMax().compareTo(t.moistureZeroLimit()) < 0, "moistureZeroLimit",
                    "The zero point must be above the highest target.");
        }
        whole(v, "freshDays", t.freshDays(), "Days that count as fresh", 1, MAX_DAYS_LIMIT);
        whole(v, "staleDays", t.staleDays(), "Days at which freshness reaches zero", 1, MAX_DAYS_LIMIT);
        whole(v, "maxDaysSinceHarvest", t.maxDaysSinceHarvest(), "Longest accepted days since harvest", 1, MAX_DAYS_LIMIT);
        if (t.freshDays() != null && t.staleDays() != null) {
            v.check(t.staleDays() > t.freshDays(), "staleDays", "Must be more than the fresh days.");
        }
        if (t.staleDays() != null && t.maxDaysSinceHarvest() != null) {
            v.check(t.maxDaysSinceHarvest() >= t.staleDays(), "maxDaysSinceHarvest", "Must be at least the stale days.");
        }
        whole(v, "weightMoisture", t.weightMoisture(), "Moisture weight", 0, Weights.TOTAL);
        whole(v, "weightFreshness", t.weightFreshness(), "Freshness weight", 0, Weights.TOTAL);
        whole(v, "weightStorage", t.weightStorage(), "Storage weight", 0, Weights.TOTAL);
        whole(v, "weightEvidence", t.weightEvidence(), "Evidence weight", 0, Weights.TOTAL);
        if (t.weightMoisture() != null && t.weightFreshness() != null && t.weightStorage() != null
                && t.weightEvidence() != null) {
            int sum = t.weightMoisture() + t.weightFreshness() + t.weightStorage() + t.weightEvidence();
            v.check(sum == Weights.TOTAL, "weights", "The four weights must add up to 100 (now " + sum + ").");
        }
        validateStorage(v, t.storageMapping());
        whole(v, "minEvidenceSamples", t.minEvidenceSamples(), "Minimum past inspections", 1, MAX_MIN_SAMPLES);
        whole(v, "likelyThreshold", t.likelyThreshold(), "Likely from score", 0, Weights.TOTAL);
        whole(v, "unlikelyThreshold", t.unlikelyThreshold(), "Unlikely below score", 0, Weights.TOTAL);
        if (t.likelyThreshold() != null && t.unlikelyThreshold() != null) {
            v.check(t.unlikelyThreshold() < t.likelyThreshold(), "unlikelyThreshold",
                    "Must be below the Likely threshold.");
        }
        whole(v, "waitMediumMinutes", t.waitMediumMinutes(), "Medium wait from", 1, MAX_WAIT_MINUTES);
        whole(v, "waitHighMinutes", t.waitHighMinutes(), "High wait from", 1, MAX_WAIT_MINUTES);
        if (t.waitMediumMinutes() != null && t.waitHighMinutes() != null) {
            v.check(t.waitHighMinutes() > t.waitMediumMinutes(), "waitHighMinutes", "Must be more than the medium wait.");
        }
        fraction(v, "penaltyMedium", t.penaltyMedium(), "Medium wait penalty");
        fraction(v, "penaltyHigh", t.penaltyHigh(), "High wait penalty");
        if (t.penaltyMedium() != null && t.penaltyHigh() != null) {
            v.check(t.penaltyHigh().compareTo(t.penaltyMedium()) >= 0, "penaltyHigh",
                    "Must be at least the medium penalty.");
        }
        v.maxLength("notes", t.notes(), MAX_NOTES, "Notes");
        v.throwIfInvalid();
    }

    private static void validateStorage(Validator v, Map<String, BigDecimal> mapping) {
        v.check(!mapping.isEmpty(), "storageMapping", "Add at least one storage condition.")
                .check(mapping.size() <= MAX_STORAGE_CATEGORIES, "storageMapping",
                        "Use at most " + MAX_STORAGE_CATEGORIES + " storage conditions.");
        int i = 0;
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (var entry : mapping.entrySet()) {
            String field = "storageMapping[" + i++ + "]";
            String name = entry.getKey() == null ? "" : entry.getKey().trim();
            v.check(!name.isEmpty() && name.length() <= MAX_CATEGORY_LENGTH, field,
                    "Each storage condition needs a name of up to " + MAX_CATEGORY_LENGTH + " characters.")
                    .check(seen.add(name.toLowerCase(java.util.Locale.ROOT)), field, "Storage names must be unique.");
            fraction(v, field, entry.getValue(), "Storage value");
        }
    }

    private static void percent(Validator v, String field, BigDecimal value, String label) {
        v.required(field, value, label);
        if (value != null) {
            v.check(value.signum() >= 0 && value.compareTo(HUNDRED) <= 0, field, label + " must be 0-100%.")
                    .check(value.scale() <= 2, field, "Use at most two decimal places.");
        }
    }

    private static void fraction(Validator v, String field, BigDecimal value, String label) {
        v.required(field, value, label);
        if (value != null) {
            v.check(value.signum() >= 0 && value.compareTo(BigDecimal.ONE) <= 0, field, label + " must be 0-1.")
                    .check(value.scale() <= 2, field, "Use at most two decimal places.");
        }
    }

    private static void whole(Validator v, String field, Integer value, String label, int min, int max) {
        v.required(field, value, label);
        if (value != null) {
            v.check(value >= min && value <= max, field, label + " must be " + min + "-" + max + ".");
        }
    }
}
