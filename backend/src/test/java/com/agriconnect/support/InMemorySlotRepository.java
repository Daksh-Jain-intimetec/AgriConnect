package com.agriconnect.support;

import com.agriconnect.shared.domain.Quantity;
import com.agriconnect.slot.domain.Slot;
import com.agriconnect.slot.domain.SlotRepository;
import com.agriconnect.slot.domain.SlotStatus;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Mirrors the conditional updates of the real repository. */
public class InMemorySlotRepository implements SlotRepository {

    private final Map<Long, Slot> store = new LinkedHashMap<>();
    private long nextId = 1;

    @Override
    public Optional<Slot> findById(long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Slot> findByIds(Collection<Long> ids) {
        return ids.stream().map(store::get).filter(java.util.Objects::nonNull).toList();
    }

    @Override
    public List<Slot> findForCentre(long centreId, Long cropId, LocalDate from, LocalDate to) {
        return store.values().stream()
                .filter(s -> s.centreId() == centreId && (cropId == null || s.cropId() == cropId))
                .filter(s -> !s.date().isBefore(from) && !s.date().isAfter(to))
                .sorted(Comparator.comparing(Slot::date).thenComparing(Slot::startTime))
                .toList();
    }

    @Override
    public List<Slot> findOpen(Collection<Long> centreIds, long cropId, LocalDate from, LocalDate to) {
        return store.values().stream()
                .filter(s -> centreIds.contains(s.centreId()) && s.cropId() == cropId && s.status() == SlotStatus.OPEN)
                .filter(s -> !s.date().isBefore(from) && !s.date().isAfter(to))
                .sorted(Comparator.comparing(Slot::date).thenComparing(Slot::startTime))
                .toList();
    }

    @Override
    public boolean existsWindow(long centreId, long cropId, LocalDate date, LocalTime start) {
        return store.values().stream().anyMatch(s -> s.centreId() == centreId && s.cropId() == cropId
                && s.date().equals(date) && s.startTime().equals(start));
    }

    @Override
    public Slot create(Slot slot, long createdBy) {
        Slot stored = new Slot(nextId++, slot.centreId(), slot.cropId(), slot.date(), slot.startTime(), slot.endTime(),
                slot.capacity(), Quantity.ZERO, slot.status());
        store.put(stored.id(), stored);
        return stored;
    }

    @Override
    public synchronized boolean reserve(long slotId, Quantity quantity) {
        Slot s = store.get(slotId);
        Quantity after = s.reserved().plus(quantity);
        if (s.status() != SlotStatus.OPEN || after.isGreaterThan(s.capacity())) {
            return false;
        }
        put(s, s.capacity(), after, s.status());
        return true;
    }

    @Override
    public synchronized void release(long slotId, Quantity quantity) {
        Slot s = store.get(slotId);
        Quantity after = quantity.isGreaterThan(s.reserved()) ? Quantity.ZERO : s.reserved().minus(quantity);
        put(s, s.capacity(), after, s.status());
    }

    @Override
    public boolean changeCapacity(long slotId, Quantity capacity) {
        Slot s = store.get(slotId);
        if (s.status() == SlotStatus.INACTIVE || s.reserved().isGreaterThan(capacity)) {
            return false;
        }
        put(s, capacity, s.reserved(), s.status());
        return true;
    }

    @Override
    public boolean changeStatus(long slotId, SlotStatus from, SlotStatus to) {
        Slot s = store.get(slotId);
        if (s.status() != from || (to == SlotStatus.INACTIVE && !s.reserved().isZero())) {
            return false;
        }
        put(s, s.capacity(), s.reserved(), to);
        return true;
    }

    private void put(Slot s, Quantity capacity, Quantity reserved, SlotStatus status) {
        store.put(s.id(), new Slot(s.id(), s.centreId(), s.cropId(), s.date(), s.startTime(), s.endTime(), capacity,
                reserved, status));
    }

    public int count() {
        return store.size();
    }
}
