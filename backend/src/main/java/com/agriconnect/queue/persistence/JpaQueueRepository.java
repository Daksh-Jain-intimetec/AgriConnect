package com.agriconnect.queue.persistence;

import com.agriconnect.queue.domain.QueueEntry;
import com.agriconnect.queue.domain.QueueRepository;
import com.agriconnect.queue.domain.QueueStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaQueueRepository implements QueueRepository {

    private final QueueEntryJpaRepository jpa;
    private final Clock clock;

    public JpaQueueRepository(QueueEntryJpaRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    public Optional<QueueEntry> findById(long id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<QueueEntry> findByBooking(long bookingId) {
        return jpa.findByBookingId(bookingId).map(this::toDomain);
    }

    @Override
    public List<QueueEntry> findByBookings(Collection<Long> bookingIds) {
        if (bookingIds.isEmpty()) {
            return List.of();
        }
        return jpa.findByBookingIdIn(bookingIds).stream().map(this::toDomain).toList();
    }

    @Override
    public List<QueueEntry> forDay(long centreId, LocalDate date) {
        return jpa.findByCentreIdAndQueueDateOrderByQueueNumberAsc(centreId, date).stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<QueueEntry> nextWaiting(long centreId, LocalDate date) {
        return jpa.lockNextWaiting(centreId, date).map(this::toDomain);
    }

    @Override
    public int nextNumber(long centreId, LocalDate date) {
        return jpa.maxNumber(centreId, date) + 1;
    }

    @Override
    public QueueEntry create(QueueEntry entry) {
        var entity = new QueueEntryEntity(entry.bookingId(), entry.centreId(), entry.queueDate(), entry.number(),
                entry.status().name(), entry.checkedInBy(), local(entry.checkedInAt()));
        return toDomain(jpa.saveAndFlush(entity));
    }

    @Override
    public boolean changeStatus(QueueEntry changed, QueueStatus expected) {
        return jpa.changeStatus(changed.id(), expected.name(), changed.status().name(), local(changed.calledAt()),
                changed.calledBy(), local(changed.serviceStartedAt()), local(changed.completedAt()),
                changed.noShowReason()) == 1;
    }

    private LocalDateTime local(Instant instant) {
        return instant == null ? null : LocalDateTime.ofInstant(instant, clock.getZone());
    }

    private Instant instant(LocalDateTime time) {
        return time == null ? null : time.atZone(clock.getZone()).toInstant();
    }

    private QueueEntry toDomain(QueueEntryEntity e) {
        return new QueueEntry(e.getId(), e.getBookingId(), e.getCentreId(), e.getQueueDate(), e.getQueueNumber(),
                QueueStatus.valueOf(e.getStatus()), e.getCheckedInBy(), instant(e.getCheckedInAt()),
                instant(e.getCalledAt()), e.getCalledBy(), instant(e.getServiceStartedAt()),
                instant(e.getCompletedAt()), e.getNoShowReason());
    }
}
