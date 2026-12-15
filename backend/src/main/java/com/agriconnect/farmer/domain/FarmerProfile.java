package com.agriconnect.farmer.domain;

import java.util.Objects;

/** Farm-side details of a farmer. Identity and contact details live on the user account. */
public final class FarmerProfile {

    private final Long id;
    private final long userId;
    private final String village;
    private final String district;
    private final String state;
    private final VerificationStatus verificationStatus;

    public FarmerProfile(Long id, long userId, String village, String district, String state,
                         VerificationStatus verificationStatus) {
        this.id = id;
        this.userId = userId;
        this.village = village;
        this.district = Objects.requireNonNull(district);
        this.state = state;
        this.verificationStatus = Objects.requireNonNull(verificationStatus);
    }

    public static FarmerProfile newlyRegistered(long userId, String village, String district, String state) {
        return new FarmerProfile(null, userId, trimToNull(village), district.trim(), trimToNull(state),
                VerificationStatus.PENDING);
    }

    public FarmerProfile withLocation(String newVillage, String newDistrict, String newState) {
        return new FarmerProfile(id, userId, trimToNull(newVillage), newDistrict.trim(), trimToNull(newState),
                verificationStatus);
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public Long id() { return id; }
    public long userId() { return userId; }
    public String village() { return village; }
    public String district() { return district; }
    public String state() { return state; }
    public VerificationStatus verificationStatus() { return verificationStatus; }
}
