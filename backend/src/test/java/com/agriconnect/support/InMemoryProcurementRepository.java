package com.agriconnect.support;

import com.agriconnect.procurement.domain.Procurement;
import com.agriconnect.procurement.domain.ProcurementRepository;
import com.agriconnect.procurement.domain.ProcurementSearch;
import com.agriconnect.procurement.domain.ProcurementStatus;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryProcurementRepository implements ProcurementRepository {

    private final Map<Long, Procurement> store = new LinkedHashMap<>();
    private long nextId = 1;

    @Override
    public Optional<Procurement> findById(long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Optional<Procurement> findByBooking(long bookingId) {
        return store.values().stream().filter(p -> p.bookingId() == bookingId).findFirst();
    }

    @Override
    public List<Procurement> findByBookings(Collection<Long> bookingIds) {
        return store.values().stream().filter(p -> bookingIds.contains(p.bookingId())).toList();
    }

    @Override
    public Procurement create(Procurement p) {
        if (findByBooking(p.bookingId()).isPresent()) {
            throw new ConflictException("PROCUREMENT_EXISTS", "This booking already has a procurement.");
        }
        Procurement stored = new Procurement(nextId++, p.bookingId(), p.inspectionId(), p.centreId(), p.cropId(),
                p.farmerId(), p.procurementDate(), p.acceptedQuantity(), p.rateConfigId(), p.amounts(),
                p.adjustmentReason(), p.status(), p.createdBy(), p.createdAt(), p.decidedBy(), p.decidedAt(),
                p.decisionReason());
        store.put(stored.id(), stored);
        return stored;
    }

    @Override
    public boolean update(Procurement changed, ProcurementStatus expected) {
        Procurement current = store.get(changed.id());
        if (current == null || current.status() != expected) {
            return false;
        }
        store.put(changed.id(), changed);
        return true;
    }

    @Override
    public Page<Procurement> search(ProcurementSearch s, PageRequest pageRequest) {
        List<Procurement> all = store.values().stream()
                .filter(p -> s.centreId() == null || p.centreId() == s.centreId())
                .filter(p -> s.farmerId() == null || p.farmerId() == s.farmerId())
                .filter(p -> s.status() == null || p.status() == s.status())
                .sorted(Comparator.comparing(Procurement::id).reversed()).toList();
        return InMemoryPages.page(all, pageRequest);
    }

    @Override
    public Page<Long> bookingsAwaitingProcurement(long centreId, PageRequest pageRequest) {
        return InMemoryPages.page(List.of(), pageRequest);
    }
}
