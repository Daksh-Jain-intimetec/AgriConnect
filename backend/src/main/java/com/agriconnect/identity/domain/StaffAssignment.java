package com.agriconnect.identity.domain;

/**
 * Links an officer or manager to a centre they may work on. canManageRates and canManagePayments are the
 * separately granted rate and payment permissions for centre managers (requirements section 3); only an admin can
 * grant them.
 */
public record StaffAssignment(Long id, long userId, long centreId, boolean active, boolean canManageRates,
                              boolean canManagePayments) {

    public static StaffAssignment assign(long userId, long centreId, boolean canManageRates) {
        return assign(userId, centreId, canManageRates, false);
    }

    public static StaffAssignment assign(long userId, long centreId, boolean canManageRates, boolean canManagePayments) {
        return new StaffAssignment(null, userId, centreId, true, canManageRates, canManagePayments);
    }

    public StaffAssignment reactivate(boolean rates) {
        return reactivate(rates, false);
    }

    public StaffAssignment reactivate(boolean rates, boolean payments) {
        return new StaffAssignment(id, userId, centreId, true, rates, payments);
    }

    public StaffAssignment end() {
        return new StaffAssignment(id, userId, centreId, false, false, false);
    }

    public StaffAssignment withRatePermission(boolean rates) {
        return new StaffAssignment(id, userId, centreId, active, rates, canManagePayments);
    }

    public StaffAssignment withPaymentPermission(boolean payments) {
        return new StaffAssignment(id, userId, centreId, active, canManageRates, payments);
    }
}
