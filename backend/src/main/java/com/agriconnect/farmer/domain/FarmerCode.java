package com.agriconnect.farmer.domain;

/** Farmer ids shown to people: KIS-00001, KIS-00002, ... and KIS-100000 after KIS-99999. */
public final class FarmerCode {

    public static final String PREFIX = "KIS-";

    private FarmerCode() {
    }

    public static String of(long sequence) {
        if (sequence < 1) {
            throw new IllegalArgumentException("Sequence starts at 1");
        }
        return PREFIX + String.format("%05d", sequence);
    }
}
