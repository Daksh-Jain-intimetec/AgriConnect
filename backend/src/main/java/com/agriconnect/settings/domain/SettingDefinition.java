package com.agriconnect.settings.domain;

import com.agriconnect.shared.domain.ValidationException;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * The shared settings an admin may edit, with the type and range each must respect. Settings stored in the
 * database but not listed here are shown read-only.
 */
public enum SettingDefinition {

    AI_ENABLEMENT_THRESHOLD("ai.enablement.threshold", Type.INTEGER, 1, 1_000_000, "completed bookings"),
    CANCELLATION_CUTOFF_HOURS("booking.cancellation.min-hours-before-slot", Type.INTEGER, 0, 168, "hours"),
    FARMER_VERIFICATION_ENABLED("farmer.verification.enabled", Type.BOOLEAN, 0, 0, null),
    ADVISOR_ENABLED("advisor.enabled", Type.BOOLEAN, 0, 0, null),
    PAYMENT_MAX_ATTEMPTS("payment.max-attempts", Type.INTEGER, 1, 10, "attempts"),
    FORECAST_WINDOW_WEEKS("forecast.window-weeks", Type.INTEGER, 1, 26, "weeks"),
    OTP_EXPIRY_MINUTES("otp.expiry-minutes", Type.INTEGER, 1, 30, "minutes"),
    OTP_MAX_ATTEMPTS("otp.max-attempts", Type.INTEGER, 1, 10, "attempts"),
    OTP_RESEND_SECONDS("otp.resend-seconds", Type.INTEGER, 15, 600, "seconds");

    public enum Type { INTEGER, BOOLEAN }

    private final String key;
    private final Type type;
    private final long min;
    private final long max;
    private final String unit;

    SettingDefinition(String key, Type type, long min, long max, String unit) {
        this.key = key;
        this.type = type;
        this.min = min;
        this.max = max;
        this.unit = unit;
    }

    public static Optional<SettingDefinition> forKey(String key) {
        return Arrays.stream(values()).filter(d -> d.key.equals(key)).findFirst();
    }

    /** Returns the canonical stored form of the value, or throws a field error for "value". */
    public String normalise(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            throw ValidationException.single("value", "Enter a value.");
        }
        return switch (type) {
            case BOOLEAN -> {
                String lower = value.toLowerCase(Locale.ROOT);
                if (!lower.equals("true") && !lower.equals("false")) {
                    throw ValidationException.single("value", "Choose yes or no.");
                }
                yield lower;
            }
            case INTEGER -> {
                long number;
                try {
                    number = Long.parseLong(value);
                } catch (NumberFormatException e) {
                    throw ValidationException.single("value", "Enter a whole number.");
                }
                if (number < min || number > max) {
                    throw ValidationException.single("value", "Enter a number from " + min + " to " + max + ".");
                }
                yield Long.toString(number);
            }
        };
    }

    public String key() { return key; }
    public Type type() { return type; }
    public long min() { return min; }
    public long max() { return max; }
    public String unit() { return unit; }
}
