package com.agriconnect.identity.domain;

import java.util.Set;

/** Which centres an officer or manager may act on. */
public interface StaffAssignmentRepository {

    Set<Long> activeCentreIdsFor(long userId);
}
