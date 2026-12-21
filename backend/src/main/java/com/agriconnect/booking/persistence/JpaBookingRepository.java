package com.agriconnect.booking.persistence;

import com.agriconnect.booking.domain.Booking;
import com.agriconnect.booking.domain.BookingReference;
import com.agriconnect.booking.domain.BookingRepository;
import com.agriconnect.booking.domain.BookingSearch;
import com.agriconnect.booking.domain.BookingStatus;
import com.agriconnect.booking.domain.BookingStatusChange;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.domain.Quantity;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaBookingRepository implements BookingRepository {

    private static final List<String> ACTIVE = List.of(BookingStatus.CONFIRMED.name(), BookingStatus.CHECKED_IN.name());

    private final BookingJpaRepository jpa;
    private final BookingStatusHistoryJpaRepository history;
    private final Clock clock;

    public JpaBookingRepository(BookingJpaRepository jpa, BookingStatusHistoryJpaRepository history, Clock clock) {
        this.jpa = jpa;
        this.history = history;
        this.clock = clock;
    }

    @Override
    public Optional<Booking> findById(long id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public List<Booking> findByIds(java.util.Collection<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return jpa.findAllById(ids).stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<Booking> findByReference(String reference) {
        return jpa.findByReference(reference).map(this::toDomain);
    }

    @Override
    public boolean existsByReference(String reference) {
        return jpa.existsByReference(reference);
    }

    @Override
    public boolean hasActiveBooking(long farmerId, long slotId) {
        return jpa.existsByFarmerIdAndSlotIdAndStatusIn(farmerId, slotId, ACTIVE);
    }

    @Override
    public Page<Booking> findByFarmer(long farmerId, BookingStatus status, PageRequest pageRequest) {
        var result = jpa.findByFarmer(farmerId, status == null ? null : status.name(), pageable(pageRequest));
        return new Page<>(result.getContent().stream().map(this::toDomain).toList(), pageRequest.page(),
                pageRequest.size(), result.getTotalElements());
    }

    @Override
    public Page<Booking> search(BookingSearch search, PageRequest pageRequest) {
        String text = search.text() == null || search.text().isBlank() ? null : search.text().trim();
        String like = text == null ? null : "%" + text.toLowerCase(Locale.ROOT) + "%";
        String reference = text == null ? null : Optional.ofNullable(BookingReference.normalise(text)).orElse(text);
        var result = jpa.search(search.centreId(), search.date(),
                search.status() == null ? null : search.status().name(), like, reference, pageable(pageRequest));
        return new Page<>(result.getContent().stream().map(this::toDomain).toList(), pageRequest.page(),
                pageRequest.size(), result.getTotalElements());
    }

    @Override
    public Map<BookingStatus, Long> countByStatus(long centreId, LocalDate date) {
        Map<BookingStatus, Long> counts = new EnumMap<>(BookingStatus.class);
        for (BookingStatus status : BookingStatus.values()) {
            counts.put(status, 0L);
        }
        for (Object[] row : jpa.countByStatus(centreId, date)) {
            counts.put(BookingStatus.valueOf((String) row[0]), ((Number) row[1]).longValue());
        }
        return counts;
    }

    @Override
    public Booking create(Booking booking, long actorId) {
        LocalDateTime now = LocalDateTime.now(clock);
        var entity = jpa.saveAndFlush(new BookingEntity(booking.reference(), booking.farmerId(), booking.slotId(),
                booking.centreId(), booking.cropId(), booking.slotDate(), booking.declaredQuantity().value(),
                booking.status().name(), now));
        history.save(new BookingStatusHistoryEntity(entity.getId(), null, booking.status().name(), actorId, null, now));
        return toDomain(entity);
    }

    @Override
    public boolean changeStatus(Booking changed, BookingStatus expected, long actorId, String reason) {
        LocalDateTime now = LocalDateTime.now(clock);
        if (jpa.changeStatus(changed.id(), expected.name(), changed.status().name(), now) != 1) {
            return false;
        }
        history.save(new BookingStatusHistoryEntity(changed.id(), expected.name(), changed.status().name(), actorId,
                reason, now));
        return true;
    }

    @Override
    public List<BookingStatusChange> history(long bookingId) {
        return history.findByBookingIdOrderByChangedAtAscIdAsc(bookingId).stream()
                .map(h -> new BookingStatusChange(h.getFromStatus() == null ? null : BookingStatus.valueOf(h.getFromStatus()),
                        BookingStatus.valueOf(h.getToStatus()), h.getActorId(), h.getReason(), instant(h.getChangedAt())))
                .toList();
    }

    private static org.springframework.data.domain.PageRequest pageable(PageRequest request) {
        return org.springframework.data.domain.PageRequest.of(request.page(), request.size());
    }

    private java.time.Instant instant(LocalDateTime time) {
        return time.atZone(zone()).toInstant();
    }

    private ZoneId zone() {
        return clock.getZone();
    }

    private Booking toDomain(BookingEntity e) {
        return new Booking(e.getId(), e.getReference(), e.getFarmerId(), e.getSlotId(), e.getCentreId(),
                e.getCropId(), e.getSlotDate(), Quantity.of(e.getDeclaredQty()), BookingStatus.valueOf(e.getStatus()),
                instant(e.getCreatedAt()), instant(e.getUpdatedAt()));
    }
}
