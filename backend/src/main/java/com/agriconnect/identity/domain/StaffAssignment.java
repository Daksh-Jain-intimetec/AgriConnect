package com.agriconnect.identity.domain;

/**
 * Links an officer or manager to a centre they may work on. canManageRates is the separately granted
 * rate permission for centre managers (requirements section 3); only an admin can grant it.
 */
public record StaffAssignment(Long id, long userId, long centreId, boolean active, boolean canManageRates) {

    public static StaffAssignment assign(long userId, long centreId, boolean canManageRates) {
        return new StaffAssignment(null, userId, centreId, true, canManageRates);
    }

    public StaffAssignment reactivate(boolean rates) {
        return new StaffAssignment(id, userId, centreId, true, rates);
    }

    public StaffAssignment end() {
        return new StaffAssignment(id, userId, centreId, false, false);
    }

    public StaffAssignment withRatePermission(boolean rates) {
        return new StaffAssignment(id, userId, centreId, active, rates);
    }
}
