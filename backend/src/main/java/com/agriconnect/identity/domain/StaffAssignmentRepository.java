package com.agriconnect.identity.domain;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Which centres an officer or manager may act on. */
public interface StaffAssignmentRepository {

    Set<Long> activeCentreIdsFor(long userId);

    List<StaffAssignment> activeFor(long userId);

    /** The assignment row for this user and centre, active or ended. */
    Optional<StaffAssignment> find(long userId, long centreId);

    List<StaffAssignment> activeAtCentre(long centreId);

    StaffAssignment save(StaffAssignment assignment, long changedBy);
}
