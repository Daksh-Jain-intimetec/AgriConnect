package com.agriconnect.crop.domain;

import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.Validator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * A crop in the master catalogue. The code and unit are fixed once created because bookings, rates and
 * procurements refer to them. Crops are deactivated, never deleted (FR-3.6).
 */
public record Crop(Long id, String code, String name, CropUnit unit, List<QualityParameter> qualityParameters,
                   boolean active) {

    public static final int MAX_QUALITY_PARAMETERS = 15;
    private static final Pattern CODE = Pattern.compile("^[A-Z][A-Z0-9_]{1,29}$");

    public Crop {
        qualityParameters = qualityParameters == null ? List.of() : List.copyOf(qualityParameters);
    }

    public static Crop create(String code, String name, CropUnit unit, List<QualityParameter> parameters) {
        Validator validator = new Validator()
                .required("code", code, "Crop code")
                .check(code == null || code.isBlank() || CODE.matcher(normaliseCode(code)).matches(), "code",
                        "Use 2-30 capital letters, digits or underscores, starting with a letter (e.g. WHEAT).")
                .required("unit", unit, "Unit");
        validateDetails(validator, name, parameters);
        validator.throwIfInvalid();
        return new Crop(null, normaliseCode(code), name.trim(), unit, normalise(parameters), true);
    }

    public Crop withDetails(String newName, List<QualityParameter> parameters) {
        Validator validator = new Validator();
        validateDetails(validator, newName, parameters);
        validator.throwIfInvalid();
        return new Crop(id, code, newName.trim(), unit, normalise(parameters), active);
    }

    public Crop activate() {
        if (active) {
            throw new ConflictException("ALREADY_ACTIVE", "This crop is already active.");
        }
        return new Crop(id, code, name, unit, qualityParameters, true);
    }

    public Crop deactivate() {
        if (!active) {
            throw new ConflictException("ALREADY_INACTIVE", "This crop is already inactive.");
        }
        return new Crop(id, code, name, unit, qualityParameters, false);
    }

    public static String normaliseCode(String code) {
        return code == null ? null : code.trim().toUpperCase(Locale.ROOT);
    }

    private static void validateDetails(Validator validator, String name, List<QualityParameter> parameters) {
        validator.required("name", name, "Crop name").maxLength("name", name, 80, "Crop name");
        List<QualityParameter> list = parameters == null ? List.of() : parameters;
        validator.check(list.size() <= MAX_QUALITY_PARAMETERS, "qualityParameters",
                "A crop can have at most " + MAX_QUALITY_PARAMETERS + " quality parameters.");
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < list.size(); i++) {
            QualityParameter parameter = list.get(i);
            if (parameter == null) {
                validator.check(false, "qualityParameters[" + i + "].name", "Parameter key is required.");
                continue;
            }
            parameter.validate(validator, i);
            if (parameter.name() != null && !parameter.name().isBlank() && !seen.add(parameter.name().trim())) {
                validator.check(false, "qualityParameters[" + i + "].name", "Each parameter key must be unique.");
            }
        }
    }

    private static List<QualityParameter> normalise(List<QualityParameter> parameters) {
        return parameters == null ? List.of() : parameters.stream().map(QualityParameter::normalised).toList();
    }
}
