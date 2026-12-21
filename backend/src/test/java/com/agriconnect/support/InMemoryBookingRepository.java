package com.agriconnect.support;

import com.agriconnect.booking.domain.Booking;
import com.agriconnect.booking.domain.BookingRepository;
import com.agriconnect.booking.domain.BookingSearch;
import com.agriconnect.booking.domain.BookingStatus;
import com.agriconnect.booking.domain.BookingStatusChange;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryBookingRepository implements BookingRepository {

    private final Map<Long, Booking> store = new LinkedHashMap<>();
    private final List<Map.Entry<Long, BookingStatusChange>> history = new ArrayList<>();
    private long nextId = 1;

    @Override
    public Optional<Booking> findById(long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Booking> findByIds(Collection<Long> ids) {
        return ids.stream().map(store::get).filter(java.util.Objects::nonNull).toList();
    }

    @Override
    public Optional<Booking> findByReference(String reference) {
        return store.values().stream().filter(b -> b.reference().equals(reference)).findFirst();
    }

    @Override
    public boolean existsByReference(String reference) {
        return findByReference(reference).isPresent();
    }

    @Override
    public boolean hasActiveBooking(long farmerId, long slotId) {
        return store.values().stream().anyMatch(b -> b.farmerId() == farmerId && b.slotId() == slotId
                && b.status().isActive());
    }

    @Override
    public Page<Booking> findByFarmer(long farmerId, BookingStatus status, PageRequest pageRequest) {
        return page(store.values().stream().filter(b -> b.farmerId() == farmerId)
                .filter(b -> status == null || b.status() == status).toList(), pageRequest);
    }

    @Override
    public Page<Booking> search(BookingSearch search, PageRequest pageRequest) {
        return page(store.values().stream().filter(b -> b.centreId() == search.centreId())
                .filter(b -> search.date() == null || b.slotDate().equals(search.date()))
                .filter(b -> search.status() == null || b.status() == search.status())
                .filter(b -> search.text() == null || b.reference().equalsIgnoreCase(search.text().trim()))
                .toList(), pageRequest);
    }

    @Override
    public Map<BookingStatus, Long> countByStatus(long centreId, LocalDate date) {
        Map<BookingStatus, Long> counts = new EnumMap<>(BookingStatus.class);
        for (BookingStatus s : BookingStatus.values()) {
            counts.put(s, 0L);
        }
        store.values().stream().filter(b -> b.centreId() == centreId && b.slotDate().equals(date))
                .forEach(b -> counts.merge(b.status(), 1L, Long::sum));
        return counts;
    }

    @Override
    public Booking create(Booking b, long actorId) {
        Instant now = Instant.parse("2026-12-09T09:00:00Z");
        Booking stored = new Booking(nextId++, b.reference(), b.farmerId(), b.slotId(), b.centreId(), b.cropId(),
                b.slotDate(), b.declaredQuantity(), b.status(), now, now);
        store.put(stored.id(), stored);
        history.add(Map.entry(stored.id(), new BookingStatusChange(null, stored.status(), actorId, null, now)));
        return stored;
    }

    @Override
    public boolean changeStatus(Booking changed, BookingStatus expected, long actorId, String reason) {
        Booking current = store.get(changed.id());
        if (current == null || current.status() != expected) {
            return false;
        }
        store.put(changed.id(), changed);
        history.add(Map.entry(changed.id(), new BookingStatusChange(expected, changed.status(), actorId, reason,
                Instant.parse("2026-12-09T09:00:00Z"))));
        return true;
    }

    @Override
    public List<BookingStatusChange> history(long bookingId) {
        return history.stream().filter(e -> e.getKey() == bookingId).map(Map.Entry::getValue).toList();
    }

    private static Page<Booking> page(List<Booking> all, PageRequest request) {
        int from = Math.min(all.size(), request.page() * request.size());
        int to = Math.min(all.size(), from + request.size());
        return new Page<>(all.subList(from, to), request.page(), request.size(), all.size());
    }
}
