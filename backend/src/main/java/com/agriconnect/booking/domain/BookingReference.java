package com.agriconnect.booking.domain;

import java.util.Locale;
import java.util.random.RandomGenerator;
import java.util.regex.Pattern;

/**
 * Booking references look like AC-7KQ2M9XD (FR-5.2): random, so they reveal nothing about volumes, and
 * without 0/O or 1/I so they can be read out over the phone. Uniqueness is guaranteed by the database.
 */
public final class BookingReference {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int LENGTH = 8;
    private static final Pattern FORMAT = Pattern.compile("^AC-[" + ALPHABET + "]{" + LENGTH + "}$");

    private BookingReference() {
    }

    public static String generate(RandomGenerator random) {
        StringBuilder sb = new StringBuilder("AC-");
        for (int i = 0; i < LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }

    /** Upper-cases and trims what an officer typed or scanned; null if it cannot be a reference. */
    public static String normalise(String input) {
        if (input == null) {
            return null;
        }
        String value = input.trim().toUpperCase(Locale.ROOT);
        if (!value.startsWith("AC-") && value.length() == LENGTH) {
            value = "AC-" + value;
        }
        return FORMAT.matcher(value).matches() ? value : null;
    }
}
