package com.agriconnect.support;

import com.agriconnect.inspection.domain.Inspection;
import com.agriconnect.inspection.domain.InspectionRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class InMemoryInspectionRepository implements InspectionRepository {

    private final List<Inspection> store = new ArrayList<>();
    private long nextId = 1;

    @Override
    public Inspection save(Inspection i) {
        Inspection stored = new Inspection(nextId++, i.bookingId(), i.attempt(), i.actualQuantity(),
                i.acceptedQuantity(), i.moisturePercent(), i.observations(), i.grade(), i.decision(), i.remarks(),
                i.officerId(), i.inspectedAt());
        store.add(stored);
        return stored;
    }

    @Override
    public List<Inspection> findByBooking(long bookingId) {
        return store.stream().filter(i -> i.bookingId() == bookingId).toList();
    }

    @Override
    public List<Inspection> findByBookings(Collection<Long> bookingIds) {
        return store.stream().filter(i -> bookingIds.contains(i.bookingId())).toList();
    }
}
