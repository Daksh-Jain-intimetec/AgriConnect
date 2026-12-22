package com.agriconnect.advisor.domain;

/** Points available to each readiness factor. They always add up to 100 (section 10.2). */
public record Weights(int moisture, int freshness, int storage, int evidence) {

    public static final int TOTAL = 100;

    public int total() {
        return moisture + freshness + storage + evidence;
    }
}
