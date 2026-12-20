package com.agriconnect.centre.domain;

import com.agriconnect.shared.domain.Validator;
import java.math.BigDecimal;
import java.util.regex.Pattern;

/** A deduction applied when the payable amount is calculated at procurement (Phase 6). */
public record Deduction(String code, String label, DeductionType type, BigDecimal value) {

    private static final Pattern CODE = Pattern.compile("^[A-Z][A-Z0-9_]{1,29}$");
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    void validate(Validator validator, int index, BigDecimal ratePerUnit) {
        String prefix = "deductions[" + index + "].";
        validator
                .required(prefix + "code", code, "Deduction code")
                .check(code == null || code.isBlank() || CODE.matcher(code.trim()).matches(), prefix + "code",
                        "Use capital letters, digits or underscores (e.g. MANDI_FEE).")
                .required(prefix + "label", label, "Deduction label")
                .maxLength(prefix + "label", label, 60, "Deduction label")
                .required(prefix + "type", type, "Deduction type")
                .required(prefix + "value", value, "Deduction value")
                .positive(prefix + "value", value, "Deduction value");
        if (value != null && type == DeductionType.PERCENT) {
            validator.check(value.compareTo(HUNDRED) < 0, prefix + "value", "A percentage must be below 100.");
        }
        if (value != null && type == DeductionType.FIXED_PER_UNIT && ratePerUnit != null) {
            validator.check(value.compareTo(ratePerUnit) < 0, prefix + "value",
                    "A per-unit deduction must be less than the rate.");
        }
        if (value != null) {
            validator.check(value.scale() <= 2, prefix + "value", "Use at most two decimal places.");
        }
    }

    Deduction normalised() {
        return new Deduction(code.trim(), label.trim(), type, value);
    }
}
