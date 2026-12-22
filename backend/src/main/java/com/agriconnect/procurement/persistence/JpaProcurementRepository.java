package com.agriconnect.procurement.persistence;

import com.agriconnect.centre.domain.DeductionType;
import com.agriconnect.procurement.domain.AmountCalculation;
import com.agriconnect.procurement.domain.DeductionLine;
import com.agriconnect.procurement.domain.Procurement;
import com.agriconnect.procurement.domain.ProcurementRepository;
import com.agriconnect.procurement.domain.ProcurementSearch;
import com.agriconnect.procurement.domain.ProcurementStatus;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.Money;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.domain.Quantity;
import com.agriconnect.shared.persistence.JsonCodec;
import com.fasterxml.jackson.core.type.TypeReference;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
public class JpaProcurementRepository implements ProcurementRepository {

    private static final TypeReference<List<StoredDeduction>> DEDUCTIONS = new TypeReference<>() { };

    private final ProcurementJpaRepository jpa;
    private final JsonCodec json;
    private final Clock clock;

    public JpaProcurementRepository(ProcurementJpaRepository jpa, JsonCodec json, Clock clock) {
        this.jpa = jpa;
        this.json = json;
        this.clock = clock;
    }

    @Override
    public Optional<Procurement> findById(long id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<Procurement> findByBooking(long bookingId) {
        return jpa.findByBookingId(bookingId).map(this::toDomain);
    }

    @Override
    public List<Procurement> findByBookings(Collection<Long> bookingIds) {
        return bookingIds.isEmpty() ? List.of() : jpa.findByBookingIdIn(bookingIds).stream().map(this::toDomain).toList();
    }

    @Override
    public Procurement create(Procurement p) {
        AmountCalculation a = p.amounts();
        var entity = new ProcurementEntity(p.bookingId(), p.inspectionId(), p.centreId(), p.cropId(), p.farmerId(),
                p.procurementDate(), p.acceptedQuantity().value(), a.quantity().value(), a.ratePerUnit().amount(),
                p.rateConfigId(), a.gross().amount(), a.totalDeductions().amount(), deductionJson(a), a.net().amount(),
                p.adjustmentReason(), p.status().name(), p.createdBy(), local(p.createdAt()));
        try {
            return toDomain(jpa.saveAndFlush(entity));
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("PROCUREMENT_EXISTS", "This booking already has a procurement.");
        }
    }

    @Override
    public boolean update(Procurement p, ProcurementStatus expected) {
        AmountCalculation a = p.amounts();
        return jpa.decide(p.id(), expected.name(), p.status().name(), a.quantity().value(), a.ratePerUnit().amount(),
                p.rateConfigId(), a.gross().amount(), a.totalDeductions().amount(), deductionJson(a),
                a.net().amount(), p.adjustmentReason(), p.procurementDate(), p.decidedBy(), local(p.decidedAt()),
                p.decisionReason()) == 1;
    }

    @Override
    public Page<Procurement> search(ProcurementSearch search, PageRequest pageRequest) {
        var page = jpa.search(search.centreId(), search.farmerId(),
                search.status() == null ? null : search.status().name(),
                org.springframework.data.domain.PageRequest.of(pageRequest.page(), pageRequest.size()));
        return new Page<>(page.getContent().stream().map(this::toDomain).toList(), pageRequest.page(),
                pageRequest.size(), page.getTotalElements());
    }

    @Override
    public Page<Long> bookingsAwaitingProcurement(long centreId, PageRequest pageRequest) {
        var page = jpa.awaiting(centreId,
                org.springframework.data.domain.PageRequest.of(pageRequest.page(), pageRequest.size()));
        return new Page<>(page.getContent().stream().map(Number.class::cast).map(Number::longValue).toList(),
                pageRequest.page(), pageRequest.size(), page.getTotalElements());
    }

    private String deductionJson(AmountCalculation a) {
        return json.write(a.deductions().stream().map(d -> new StoredDeduction(d.code(), d.label(), d.type().name(),
                d.value(), d.amount().amount())).toList());
    }

    private Procurement toDomain(ProcurementEntity e) {
        List<DeductionLine> lines = json.read(e.getDeductionDetail(), DEDUCTIONS, List.of()).stream()
                .map(d -> new DeductionLine(d.code(), d.label(), DeductionType.valueOf(d.type()), d.value(),
                        Money.of(d.amount())))
                .toList();
        var amounts = new AmountCalculation(Quantity.of(e.getApprovedQty()), Money.of(e.getRatePerUnit()),
                Money.of(e.getGrossAmount()), lines, Money.of(e.getDeductionAmount()), Money.of(e.getNetAmount()));
        return new Procurement(e.getId(), e.getBookingId(), e.getInspectionId(), e.getCentreId(), e.getCropId(),
                e.getFarmerId(), e.getProcurementDate(), Quantity.of(e.getAcceptedQty()), e.getRateConfigId(), amounts,
                e.getAdjustmentReason(), ProcurementStatus.valueOf(e.getStatus()), e.getCreatedBy(),
                instant(e.getCreatedAt()), e.getApprovedBy(), instant(e.getApprovedAt()), e.getDecisionReason());
    }

    private LocalDateTime local(Instant instant) {
        return instant == null ? null : LocalDateTime.ofInstant(instant, clock.getZone());
    }

    private Instant instant(LocalDateTime time) {
        return time == null ? null : time.atZone(clock.getZone()).toInstant();
    }

    record StoredDeduction(String code, String label, String type, BigDecimal value, BigDecimal amount) {
    }
}
