package com.agriconnect.inspection.domain;

import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.QualityParameter;
import com.agriconnect.shared.domain.Quantity;
import com.agriconnect.shared.domain.Validator;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The officer's assessment of one checked-in booking (FR-7.1 to FR-7.4). Observations are keyed by the crop's
 * configured quality parameters, and each must fall within that parameter's configured range (FR-7.3).
 */
public record Inspection(Long id, long bookingId, int attempt, Quantity actualQuantity, Quantity acceptedQuantity,
                         BigDecimal moisturePercent, Map<String, BigDecimal> observations, String grade,
                         InspectionDecision decision, String remarks, long officerId, Instant inspectedAt) {

    public static final String MOISTURE_KEY = "moisture";
    public static final int MAX_GRADE = 20;
    public static final int MAX_REMARKS = 500;

    public Inspection {
        observations = observations == null ? Map.of() : java.util.Collections.unmodifiableMap(new LinkedHashMap<>(observations));
    }

    public static Inspection record(long bookingId, int attempt, Crop crop, InspectionInput input, long officerId,
                                    Instant now) {
        BigDecimal actual = input.actualQuantity();
        BigDecimal accepted = input.acceptedQuantity();
        InspectionDecision decision = input.decision();
        String grade = trimToNull(input.grade());
        String remarks = trimToNull(input.remarks());
        Validator v = new Validator()
                .required("actualQuantity", actual, "Actual quantity")
                .positive("actualQuantity", actual, "Actual quantity")
                .check(actual == null || actual.scale() <= Quantity.SCALE, "actualQuantity", "Use at most two decimal places.")
                .required("acceptedQuantity", accepted, "Accepted quantity")
                .check(accepted == null || accepted.signum() >= 0, "acceptedQuantity", "Accepted quantity cannot be negative.")
                .check(accepted == null || accepted.scale() <= Quantity.SCALE, "acceptedQuantity", "Use at most two decimal places.")
                .check(accepted == null || actual == null || accepted.compareTo(actual) <= 0, "acceptedQuantity",
                        "Accepted quantity cannot be more than the actual quantity.")
                .required("decision", decision, "Decision")
                .maxLength("grade", grade, MAX_GRADE, "Grade")
                .maxLength("remarks", remarks, MAX_REMARKS, "Remarks")
                .check(decision == null || decision == InspectionDecision.ACCEPTED || remarks != null, "remarks",
                        "Give a reason when the produce is not fully accepted.");
        if (decision != null && actual != null && accepted != null && actual.signum() > 0 && accepted.signum() >= 0) {
            switch (decision) {
                case ACCEPTED -> v.check(accepted.compareTo(actual) == 0, "acceptedQuantity",
                        "For Accepted, the accepted quantity must equal the actual quantity.");
                case PARTIALLY_ACCEPTED -> v.check(accepted.signum() > 0 && accepted.compareTo(actual) < 0,
                        "acceptedQuantity", "For Partially accepted, accept more than zero but less than the actual quantity.");
                case REJECTED -> v.check(accepted.signum() == 0, "acceptedQuantity",
                        "For Rejected, the accepted quantity must be zero.");
            }
        }
        Map<String, BigDecimal> observations = new LinkedHashMap<>();
        for (QualityParameter parameter : crop.qualityParameters()) {
            String field = "observations." + parameter.name();
            BigDecimal value = input.observations().get(parameter.name());
            v.required(field, value, parameter.label());
            if (value != null) {
                v.check(parameter.min() == null || value.compareTo(parameter.min()) >= 0, field,
                                parameter.label() + " must be at least " + parameter.min().toPlainString() + ".")
                        .check(parameter.max() == null || value.compareTo(parameter.max()) <= 0, field,
                                parameter.label() + " must be at most " + parameter.max().toPlainString() + ".");
                observations.put(parameter.name(), value);
            }
        }
        for (String key : input.observations().keySet()) {
            v.check(crop.qualityParameters().stream().anyMatch(p -> p.name().equals(key)), "observations." + key,
                    "This is not a quality parameter for " + crop.name() + ".");
        }
        BigDecimal moisture = observations.get(MOISTURE_KEY);
        v.check(moisture == null || (moisture.signum() >= 0 && moisture.compareTo(BigDecimal.valueOf(100)) <= 0),
                "observations." + MOISTURE_KEY, "Moisture must be between 0 and 100 percent.");
        v.throwIfInvalid();
        return new Inspection(null, bookingId, attempt, Quantity.of(actual), Quantity.of(accepted), moisture,
                observations, grade, decision, remarks, officerId, now);
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
