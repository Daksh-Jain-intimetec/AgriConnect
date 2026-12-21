package com.agriconnect.slot.persistence;

import com.agriconnect.shared.domain.Quantity;
import com.agriconnect.slot.domain.Slot;
import com.agriconnect.slot.domain.SlotRepository;
import com.agriconnect.slot.domain.SlotStatus;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaSlotRepository implements SlotRepository {

    private final SlotJpaRepository jpa;
    private final Clock clock;

    public JpaSlotRepository(SlotJpaRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    public Optional<Slot> findById(long id) {
        return jpa.findById(id).map(JpaSlotRepository::toDomain);
    }

    @Override
    public List<Slot> findByIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return jpa.findAllById(ids).stream().map(JpaSlotRepository::toDomain).toList();
    }

    @Override
    public List<Slot> findForCentre(long centreId, Long cropId, LocalDate from, LocalDate to) {
        return jpa.findForCentre(centreId, cropId, from, to).stream().map(JpaSlotRepository::toDomain).toList();
    }

    @Override
    public List<Slot> findOpen(Collection<Long> centreIds, long cropId, LocalDate from, LocalDate to) {
        if (centreIds.isEmpty()) {
            return List.of();
        }
        return jpa.findOpen(centreIds, cropId, from, to).stream().map(JpaSlotRepository::toDomain).toList();
    }

    @Override
    public boolean existsWindow(long centreId, long cropId, LocalDate date, LocalTime start) {
        return jpa.existsByCentreIdAndCropIdAndSlotDateAndStartTime(centreId, cropId, date, start);
    }

    @Override
    public Slot create(Slot slot, long createdBy) {
        if (slot.id() != null) {
            throw new IllegalArgumentException("Slot already exists: " + slot.id());
        }
        var entity = new SlotEntity(slot.centreId(), slot.cropId(), slot.date(), slot.startTime(), slot.endTime(),
                slot.capacity().value(), slot.status().name(), createdBy, now());
        return toDomain(jpa.saveAndFlush(entity));
    }

    @Override
    public boolean reserve(long slotId, Quantity quantity) {
        return jpa.reserve(slotId, quantity.value(), now()) == 1;
    }

    @Override
    public void release(long slotId, Quantity quantity) {
        jpa.release(slotId, quantity.value(), now());
    }

    @Override
    public boolean changeCapacity(long slotId, Quantity capacity) {
        return jpa.changeCapacity(slotId, capacity.value(), now()) == 1;
    }

    @Override
    public boolean changeStatus(long slotId, SlotStatus from, SlotStatus to) {
        return jpa.changeStatus(slotId, from.name(), to.name(), now()) == 1;
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    private static Slot toDomain(SlotEntity e) {
        return new Slot(e.getId(), e.getCentreId(), e.getCropId(), e.getSlotDate(), e.getStartTime(), e.getEndTime(),
                Quantity.of(e.getCapacityQty()), Quantity.of(e.getReservedQty()), SlotStatus.valueOf(e.getStatus()));
    }
}
