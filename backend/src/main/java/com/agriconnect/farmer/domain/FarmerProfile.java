package com.agriconnect.farmer.domain;

import com.agriconnect.location.domain.LocationRef;
import com.agriconnect.shared.domain.ValidationException;
import java.time.Instant;
import java.util.Objects;

/**
 * Farm-side details of a farmer. Identity and contact details live on the user account.
 * The verification status tracks the mobile number: it becomes VERIFIED when the farmer enters the one-time
 * password sent to it, goes back to PENDING when the number changes, and an admin can set it to REJECTED.
 */
public final class FarmerProfile {

    private final Long id;
    private final long userId;
    private final String farmerCode;
    private final LocationRef location;
    private final VerificationStatus verificationStatus;
    private final Instant mobileVerifiedAt;

    public FarmerProfile(Long id, long userId, String farmerCode, LocationRef location,
                         VerificationStatus verificationStatus, Instant mobileVerifiedAt) {
        this.id = id;
        this.userId = userId;
        this.farmerCode = Objects.requireNonNull(farmerCode);
        this.location = Objects.requireNonNull(location);
        this.verificationStatus = Objects.requireNonNull(verificationStatus);
        this.mobileVerifiedAt = mobileVerifiedAt;
    }

    public static FarmerProfile newlyRegistered(long userId, String farmerCode, LocationRef location) {
        requireVillage(location);
        return new FarmerProfile(null, userId, farmerCode, location, VerificationStatus.PENDING, null);
    }

    public FarmerProfile withLocation(LocationRef newLocation) {
        requireVillage(newLocation);
        return new FarmerProfile(id, userId, farmerCode, newLocation, verificationStatus, mobileVerifiedAt);
    }

    public FarmerProfile mobileVerified(Instant now) {
        return new FarmerProfile(id, userId, farmerCode, location, VerificationStatus.VERIFIED, now);
    }

    /** A new mobile number has not been proven yet. A rejected farmer stays rejected. */
    public FarmerProfile mobileChanged() {
        VerificationStatus next = verificationStatus == VerificationStatus.REJECTED
                ? VerificationStatus.REJECTED : VerificationStatus.PENDING;
        return new FarmerProfile(id, userId, farmerCode, location, next, null);
    }

    /** Admin override. Setting VERIFIED by hand records the time, as if the farmer had entered the code. */
    public FarmerProfile withVerificationStatus(VerificationStatus status, Instant now) {
        Instant verifiedAt = status == VerificationStatus.VERIFIED
                ? (mobileVerifiedAt == null ? now : mobileVerifiedAt) : null;
        return new FarmerProfile(id, userId, farmerCode, location, status, verifiedAt);
    }

    public boolean isVerified() {
        return verificationStatus == VerificationStatus.VERIFIED;
    }

    private static void requireVillage(LocationRef location) {
        if (location == null || !location.hasVillage()) {
            throw ValidationException.single("villageId", "Choose your village.");
        }
    }

    public Long id() { return id; }
    public long userId() { return userId; }
    public String farmerCode() { return farmerCode; }
    public LocationRef location() { return location; }
    public String village() { return location.village(); }
    public String district() { return location.district(); }
    public long districtId() { return location.districtId(); }
    public String state() { return location.state(); }
    public VerificationStatus verificationStatus() { return verificationStatus; }
    public Instant mobileVerifiedAt() { return mobileVerifiedAt; }
}
