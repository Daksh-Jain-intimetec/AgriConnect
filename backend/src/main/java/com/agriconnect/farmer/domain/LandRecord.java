package com.agriconnect.farmer.domain;

import com.agriconnect.location.domain.LocationRef;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.shared.domain.Validator;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * A parcel of land a farmer declares, with its supporting documents. An admin verifies or rejects it; a rejected
 * record can be corrected and sent again. A farmer needs at least one verified record before booking.
 */
public final class LandRecord {

    public static final int ADDRESS_MAX = 300;
    public static final int REASON_MAX = 300;
    private static final BigDecimal MAX_AREA_ACRES = new BigDecimal("10000");

    private final Long id;
    private final long farmerId;
    private final String surveyNumber;
    private final LocationRef location;
    private final String address;
    private final BigDecimal areaAcres;
    private final VerificationStatus verificationStatus;
    private final String rejectionReason;
    private final Long reviewedBy;
    private final Instant reviewedAt;
    private final Instant submittedAt;
    private final boolean active;

    public LandRecord(Long id, long farmerId, String surveyNumber, LocationRef location, String address,
                      BigDecimal areaAcres, VerificationStatus verificationStatus, String rejectionReason,
                      Long reviewedBy, Instant reviewedAt, Instant submittedAt, boolean active) {
        this.id = id;
        this.farmerId = farmerId;
        this.surveyNumber = Objects.requireNonNull(surveyNumber);
        this.location = Objects.requireNonNull(location);
        this.address = address;
        this.areaAcres = Objects.requireNonNull(areaAcres);
        this.verificationStatus = Objects.requireNonNull(verificationStatus);
        this.rejectionReason = rejectionReason;
        this.reviewedBy = reviewedBy;
        this.reviewedAt = reviewedAt;
        this.submittedAt = Objects.requireNonNull(submittedAt);
        this.active = active;
    }

    public static LandRecord declare(long farmerId, String surveyNumber, LocationRef location, String address,
                                     BigDecimal areaAcres, Instant now) {
        new Validator()
                .required("surveyNumber", surveyNumber, "Survey or reference number")
                .maxLength("surveyNumber", surveyNumber, 50, "Survey or reference number")
                .required("address", address, "Address")
                .maxLength("address", address, ADDRESS_MAX, "Address")
                .required("areaAcres", areaAcres, "Area")
                .positive("areaAcres", areaAcres, "Area")
                .check(areaAcres == null || areaAcres.compareTo(MAX_AREA_ACRES) <= 0, "areaAcres",
                        "Area looks too large.")
                .throwIfInvalid();
        if (location == null || !location.hasVillage()) {
            throw ValidationException.single("villageId", "Choose the village the land is in.");
        }
        return new LandRecord(null, farmerId, surveyNumber.trim(), location, address.trim(), areaAcres,
                VerificationStatus.PENDING, null, null, null, now, true);
    }

    public LandRecord approve(long reviewerId, Instant now) {
        requireActive();
        if (verificationStatus != VerificationStatus.PENDING) {
            throw new ConflictException("LAND_NOT_PENDING", "Only land records waiting for review can be verified.");
        }
        return new LandRecord(id, farmerId, surveyNumber, location, address, areaAcres, VerificationStatus.VERIFIED,
                null, reviewerId, now, submittedAt, true);
    }

    public LandRecord reject(long reviewerId, String reason, Instant now) {
        requireActive();
        new Validator()
                .required("reason", reason, "Reason")
                .maxLength("reason", reason, REASON_MAX, "Reason")
                .throwIfInvalid();
        if (verificationStatus != VerificationStatus.PENDING) {
            throw new ConflictException("LAND_NOT_PENDING", "Only land records waiting for review can be rejected.");
        }
        return new LandRecord(id, farmerId, surveyNumber, location, address, areaAcres, VerificationStatus.REJECTED,
                reason.trim(), reviewerId, now, submittedAt, true);
    }

    /** After a rejection the farmer corrects the address and adds documents, then sends it for review again. */
    public LandRecord resubmit(String newAddress, Instant now) {
        requireActive();
        if (verificationStatus != VerificationStatus.REJECTED) {
            throw new ConflictException("LAND_NOT_REJECTED", "Only a rejected land record can be sent again.");
        }
        String nextAddress = newAddress == null || newAddress.isBlank() ? address : newAddress.trim();
        new Validator().maxLength("address", nextAddress, ADDRESS_MAX, "Address").throwIfInvalid();
        return new LandRecord(id, farmerId, surveyNumber, location, nextAddress, areaAcres, VerificationStatus.PENDING,
                null, null, null, now, true);
    }

    public LandRecord deactivate() {
        if (!active) {
            throw new ConflictException("ALREADY_REMOVED", "This land record has already been removed.");
        }
        return new LandRecord(id, farmerId, surveyNumber, location, address, areaAcres, verificationStatus,
                rejectionReason, reviewedBy, reviewedAt, submittedAt, false);
    }

    public void requireOwnedBy(long farmerProfileId) {
        if (farmerId != farmerProfileId) {
            throw new ForbiddenException("This land record belongs to another farmer.");
        }
    }

    /** Documents can be added while the record waits for review or after a rejection, not once verified. */
    public void requireOpenForDocuments() {
        requireActive();
        if (verificationStatus == VerificationStatus.VERIFIED) {
            throw new ConflictException("LAND_ALREADY_VERIFIED", "This land record is already verified.");
        }
    }

    private void requireActive() {
        if (!active) {
            throw new ConflictException("ALREADY_REMOVED", "This land record has been removed.");
        }
    }

    public boolean isVerified() {
        return active && verificationStatus == VerificationStatus.VERIFIED;
    }

    public Long id() { return id; }
    public long farmerId() { return farmerId; }
    public String surveyNumber() { return surveyNumber; }
    public LocationRef location() { return location; }
    public String village() { return location.village(); }
    public String address() { return address; }
    public BigDecimal areaAcres() { return areaAcres; }
    public VerificationStatus verificationStatus() { return verificationStatus; }
    public String rejectionReason() { return rejectionReason; }
    public Long reviewedBy() { return reviewedBy; }
    public Instant reviewedAt() { return reviewedAt; }
    public Instant submittedAt() { return submittedAt; }
    public boolean active() { return active; }
}
