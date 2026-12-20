package com.agriconnect.centre.application;

import com.agriconnect.centre.domain.Centre;
import com.agriconnect.centre.domain.CentrePermissions;
import com.agriconnect.centre.domain.CentreRepository;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.StaffAssignmentRepository;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.NotFoundException;
import org.springframework.stereotype.Component;

/** Service-layer centre scoping (requirements section 3). Every centre-level read and write goes through here. */
@Component
public class CentreAccessPolicy {

    private final CentreRepository centres;
    private final StaffAssignmentRepository assignments;

    public CentreAccessPolicy(CentreRepository centres, StaffAssignmentRepository assignments) {
        this.centres = centres;
        this.assignments = assignments;
    }

    public CentrePermissions permissions(AuthenticatedUser user, long centreId) {
        return CentrePermissions.of(user, assignments.find(user.userId(), centreId));
    }

    /** Returns the centre if the user may see it. Unassigned staff get 403, not 404, for existing centres. */
    public Centre requireView(AuthenticatedUser user, long centreId) {
        Centre centre = load(centreId);
        if (!permissions(user, centreId).canView()) {
            throw new ForbiddenException("You are not assigned to this centre.");
        }
        return centre;
    }

    public Centre requireManage(AuthenticatedUser user, long centreId) {
        Centre centre = requireView(user, centreId);
        if (!permissions(user, centreId).canManage()) {
            throw new ForbiddenException("Only the centre's manager or an admin can change this.");
        }
        return centre;
    }

    public Centre requireRateManagement(AuthenticatedUser user, long centreId) {
        Centre centre = requireView(user, centreId);
        if (!permissions(user, centreId).canManageRates()) {
            throw new ForbiddenException("Changing rates needs rate permission for this centre. Ask an admin.");
        }
        return centre;
    }

    private Centre load(long centreId) {
        return centres.findById(centreId).orElseThrow(() -> new NotFoundException("Centre", centreId));
    }
}
