package com.agriconnect.farmer.domain;

import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ForbiddenException;
import java.math.BigDecimal;
import java.util.Objects;

public final class LandRecord {

    private final Long id;
    private final long farmerId;
    private final String surveyNumber;
    private final String village;
    private final BigDecimal areaAcres;
    private final VerificationStatus verificationStatus;
    private final boolean active;

    public LandRecord(Long id, long farmerId, String surveyNumber, String village, BigDecimal areaAcres,
                      VerificationStatus verificationStatus, boolean active) {
        this.id = id;
        this.farmerId = farmerId;
        this.surveyNumber = Objects.requireNonNull(surveyNumber);
        this.village = Objects.requireNonNull(village);
        this.areaAcres = Objects.requireNonNull(areaAcres);
        this.verificationStatus = Objects.requireNonNull(verificationStatus);
        this.active = active;
    }

    public static LandRecord declare(long farmerId, String surveyNumber, String village, BigDecimal areaAcres) {
        return new LandRecord(null, farmerId, surveyNumber.trim(), village.trim(), areaAcres,
                VerificationStatus.PENDING, true);
    }

    public LandRecord deactivate() {
        if (!active) {
            throw new ConflictException("ALREADY_REMOVED", "This land record has already been removed.");
        }
        return new LandRecord(id, farmerId, surveyNumber, village, areaAcres, verificationStatus, false);
    }

    public void requireOwnedBy(long farmerProfileId) {
        if (farmerId != farmerProfileId) {
            throw new ForbiddenException("This land record belongs to another farmer.");
        }
    }

    public Long id() { return id; }
    public long farmerId() { return farmerId; }
    public String surveyNumber() { return surveyNumber; }
    public String village() { return village; }
    public BigDecimal areaAcres() { return areaAcres; }
    public VerificationStatus verificationStatus() { return verificationStatus; }
    public boolean active() { return active; }
}
