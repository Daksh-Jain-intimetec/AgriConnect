package com.agriconnect.centre.domain;

import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.StaffAssignment;
import java.util.Optional;

/**
 * What one user may do at one centre. Admins act everywhere; officers and managers only at centres they are
 * actively assigned to. Rate changes and payment status updates by a manager need the separately granted rate
 * and payment permissions. Approving procurement is part of managing a centre.
 */
public record CentrePermissions(boolean canView, boolean canManage, boolean canManageRates, boolean canManageStaff,
                                boolean canManagePayments) {

    public static final CentrePermissions NONE = new CentrePermissions(false, false, false, false, false);

    public static CentrePermissions of(AuthenticatedUser user, Optional<StaffAssignment> assignment) {
        if (user.isAdmin()) {
            return new CentrePermissions(true, true, true, true, true);
        }
        boolean assigned = assignment.filter(StaffAssignment::active).isPresent();
        if (!assigned) {
            return NONE;
        }
        boolean manager = user.hasRole(Role.CENTRE_MANAGER);
        boolean officer = user.hasRole(Role.PROCUREMENT_OFFICER);
        if (!manager && !officer) {
            return NONE;
        }
        boolean rates = manager && assignment.get().canManageRates();
        boolean payments = manager && assignment.get().canManagePayments();
        return new CentrePermissions(true, manager, rates, manager, payments);
    }
}
