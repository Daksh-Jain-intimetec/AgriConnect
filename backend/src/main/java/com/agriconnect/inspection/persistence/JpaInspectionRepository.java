package com.agriconnect.inspection.persistence;

import com.agriconnect.inspection.domain.Inspection;
import com.agriconnect.inspection.domain.InspectionDecision;
import com.agriconnect.inspection.domain.InspectionRepository;
import com.agriconnect.shared.domain.Quantity;
import com.agriconnect.shared.persistence.JsonCodec;
import com.fasterxml.jackson.core.type.TypeReference;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;

@Repository
public class JpaInspectionRepository implements InspectionRepository {

    private static final TypeReference<LinkedHashMap<String, BigDecimal>> OBSERVATIONS = new TypeReference<>() { };

    private final InspectionJpaRepository jpa;
    private final JsonCodec json;
    private final Clock clock;

    public JpaInspectionRepository(InspectionJpaRepository jpa, JsonCodec json, Clock clock) {
        this.jpa = jpa;
        this.json = json;
        this.clock = clock;
    }

    @Override
    public Inspection save(Inspection i) {
        var entity = new InspectionEntity(i.bookingId(), i.attempt(), i.actualQuantity().value(),
                i.acceptedQuantity().value(), i.moisturePercent(), json.write(i.observations()), i.grade(),
                i.decision().name(), i.remarks(), i.officerId(), LocalDateTime.ofInstant(i.inspectedAt(), clock.getZone()));
        return toDomain(jpa.saveAndFlush(entity));
    }

    @Override
    public List<Inspection> findByBooking(long bookingId) {
        return jpa.findByBookingIdOrderByAttemptNumberAsc(bookingId).stream().map(this::toDomain).toList();
    }

    @Override
    public List<Inspection> findByBookings(Collection<Long> bookingIds) {
        if (bookingIds.isEmpty()) {
            return List.of();
        }
        return jpa.findByBookingIdInOrderByAttemptNumberAsc(bookingIds).stream().map(this::toDomain).toList();
    }

    private Inspection toDomain(InspectionEntity e) {
        Map<String, BigDecimal> observations = json.read(e.getQualityObservations(), OBSERVATIONS, new LinkedHashMap<>());
        return new Inspection(e.getId(), e.getBookingId(), e.getAttemptNumber(), Quantity.of(e.getActualQty()),
                Quantity.of(e.getAcceptedQty()), e.getMoisturePercent(), observations, e.getGrade(),
                InspectionDecision.valueOf(e.getDecision()), e.getRemarks(), e.getOfficerId(),
                e.getInspectedAt().atZone(clock.getZone()).toInstant());
    }
}
