package com.agriconnect.support;

import com.agriconnect.identity.domain.StaffAssignment;
import com.agriconnect.identity.domain.StaffAssignmentRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class InMemoryStaffAssignmentRepository implements StaffAssignmentRepository {

    private final List<StaffAssignment> store = new ArrayList<>();
    private long nextId = 1;

    @Override
    public Set<Long> activeCentreIdsFor(long userId) {
        return activeFor(userId).stream().map(StaffAssignment::centreId).collect(Collectors.toSet());
    }

    @Override
    public List<StaffAssignment> activeFor(long userId) {
        return store.stream().filter(a -> a.userId() == userId && a.active()).toList();
    }

    @Override
    public Optional<StaffAssignment> find(long userId, long centreId) {
        return store.stream().filter(a -> a.userId() == userId && a.centreId() == centreId).findFirst();
    }

    @Override
    public List<StaffAssignment> activeAtCentre(long centreId) {
        return store.stream().filter(a -> a.centreId() == centreId && a.active()).toList();
    }

    @Override
    public StaffAssignment save(StaffAssignment assignment, long changedBy) {
        StaffAssignment stored = assignment.id() == null
                ? new StaffAssignment(nextId++, assignment.userId(), assignment.centreId(), assignment.active(),
                        assignment.canManageRates(), assignment.canManagePayments())
                : assignment;
        store.removeIf(a -> a.id().equals(stored.id()));
        store.add(stored);
        return stored;
    }
}
