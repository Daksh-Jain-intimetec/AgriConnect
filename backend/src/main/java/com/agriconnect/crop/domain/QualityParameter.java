package com.agriconnect.crop.domain;

import com.agriconnect.shared.domain.Validator;
import java.math.BigDecimal;
import java.util.regex.Pattern;

/**
 * One measurement an officer records during inspection, such as moisture percentage.
 * min and max bound the values an officer may enter; they are not acceptance thresholds.
 *
 * @param name machine name used as the key in inspection records, for example {@code moisture}
 */
public record QualityParameter(String name, String label, String unit, BigDecimal min, BigDecimal max) {

    private static final Pattern NAME = Pattern.compile("^[a-z][A-Za-z0-9]{0,39}$");

    /** Adds any problems with this parameter to the validator, using field names such as qualityParameters[0].label. */
    void validate(Validator validator, int index) {
        String prefix = "qualityParameters[" + index + "].";
        validator
                .required(prefix + "name", name, "Parameter key")
                .check(name == null || name.isBlank() || NAME.matcher(name).matches(), prefix + "name",
                        "Use a short key that starts with a lower-case letter, letters and digits only (e.g. moisture).")
                .required(prefix + "label", label, "Parameter label")
                .maxLength(prefix + "label", label, 60, "Parameter label")
                .maxLength(prefix + "unit", unit, 15, "Parameter unit")
                .check(min == null || max == null || max.compareTo(min) > 0, prefix + "max",
                        "Maximum must be greater than minimum.");
    }

    QualityParameter normalised() {
        return new QualityParameter(name.trim(), label.trim(), unit == null || unit.isBlank() ? null : unit.trim(),
                min, max);
    }
}
