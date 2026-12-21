package com.agriconnect.support;

import com.agriconnect.queue.domain.QueueEntry;
import com.agriconnect.queue.domain.QueueRepository;
import com.agriconnect.queue.domain.QueueStatus;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryQueueRepository implements QueueRepository {

    private final Map<Long, QueueEntry> store = new LinkedHashMap<>();
    private long nextId = 1;

    @Override
    public Optional<QueueEntry> findById(long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Optional<QueueEntry> findByBooking(long bookingId) {
        return store.values().stream().filter(e -> e.bookingId() == bookingId).findFirst();
    }

    @Override
    public List<QueueEntry> findByBookings(Collection<Long> bookingIds) {
        return store.values().stream().filter(e -> bookingIds.contains(e.bookingId())).toList();
    }

    @Override
    public List<QueueEntry> forDay(long centreId, LocalDate date) {
        return store.values().stream().filter(e -> e.centreId() == centreId && e.queueDate().equals(date))
                .sorted(Comparator.comparingInt(QueueEntry::number)).toList();
    }

    @Override
    public Optional<QueueEntry> nextWaiting(long centreId, LocalDate date) {
        return forDay(centreId, date).stream().filter(e -> e.status() == QueueStatus.WAITING).findFirst();
    }

    @Override
    public int nextNumber(long centreId, LocalDate date) {
        return forDay(centreId, date).stream().mapToInt(QueueEntry::number).max().orElse(0) + 1;
    }

    @Override
    public QueueEntry create(QueueEntry e) {
        if (findByBooking(e.bookingId()).isPresent()) {
            throw new IllegalStateException("uk_queue_booking");
        }
        QueueEntry stored = new QueueEntry(nextId++, e.bookingId(), e.centreId(), e.queueDate(), e.number(), e.status(),
                e.checkedInBy(), e.checkedInAt(), e.calledAt(), e.calledBy(), e.serviceStartedAt(), e.completedAt(),
                e.noShowReason());
        store.put(stored.id(), stored);
        return stored;
    }

    @Override
    public boolean changeStatus(QueueEntry changed, QueueStatus expected) {
        QueueEntry current = store.get(changed.id());
        if (current == null || current.status() != expected) {
            return false;
        }
        store.put(changed.id(), changed);
        return true;
    }
}
