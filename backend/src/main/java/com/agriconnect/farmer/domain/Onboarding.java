package com.agriconnect.farmer.domain;

import com.agriconnect.shared.domain.ConflictException;

/**
 * Where a farmer is in onboarding: mobile number proven by OTP, then at least one land record verified by an
 * admin. When the farmer.verification.enabled setting is off, nobody is blocked.
 */
public record Onboarding(boolean checksEnabled, boolean mobileVerified, boolean rejected, int landRecords,
                         boolean landVerified, boolean landPending) {

    public boolean canBook() {
        return !checksEnabled || (mobileVerified && landVerified && !rejected);
    }

    /** The one thing the farmer should do next, or null when nothing is missing. */
    public String nextStep() {
        if (!checksEnabled) {
            return null;
        }
        if (rejected) {
            return "ACCOUNT_REJECTED";
        }
        if (!mobileVerified) {
            return "VERIFY_MOBILE";
        }
        if (landVerified) {
            return null;
        }
        if (landPending) {
            return "WAIT_FOR_LAND_REVIEW";
        }
        return landRecords == 0 ? "ADD_LAND" : "FIX_LAND";
    }

    public void requireCanBook() {
        if (canBook()) {
            return;
        }
        switch (nextStep()) {
            case "ACCOUNT_REJECTED" -> throw new ConflictException("FARMER_REJECTED",
                    "Your account was not approved. Please contact the procurement office.");
            case "VERIFY_MOBILE" -> throw new ConflictException("MOBILE_NOT_VERIFIED",
                    "Verify your mobile number with the one-time password before booking.");
            case "WAIT_FOR_LAND_REVIEW" -> throw new ConflictException("LAND_NOT_VERIFIED",
                    "Your land record is waiting for verification. You can book once it is verified.");
            default -> throw new ConflictException("LAND_NOT_VERIFIED",
                    "Add a land record with its documents and get it verified before booking.");
        }
    }
}
