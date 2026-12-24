package com.agriconnect.booking.web;

import com.agriconnect.booking.application.BookingQueryService.Actions;
import com.agriconnect.booking.application.BookingQueryService.BookingDetails;
import com.agriconnect.booking.application.BookingQueryService.DaySummary;
import com.agriconnect.booking.application.BookingSummary;
import com.agriconnect.crop.domain.QualityParameter;
import com.agriconnect.inspection.domain.Inspection;
import com.agriconnect.queue.domain.QueueEntry;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

/** Request and response bodies for bookings, the queue and inspections. */
public final class BookingDtos {

    private BookingDtos() {
    }

    public record BookRequest(Long slotId, BigDecimal quantity, Long assessmentId) {
    }

    public record ReasonRequest(String reason) {
    }

    public record CentreRef(long id, String code, String name) {
    }

    /** Includes the crop's quality parameters so the inspection form knows what to ask for. */
    public record CropRef(long id, String name, String unit, List<QualityParameter> qualityParameters) {
    }

    public record FarmerRef(String farmerCode, String name, String mobile, String village, String district) {
    }

    public record QueueRef(long id, int number, String status, Instant checkedInAt, Instant calledAt,
                           Instant serviceStartedAt, Instant completedAt, String noShowReason) {
        public static QueueRef from(QueueEntry e) {
            return new QueueRef(e.id(), e.number(), e.status().name(), e.checkedInAt(), e.calledAt(),
                    e.serviceStartedAt(), e.completedAt(), e.noShowReason());
        }
    }

    public record InspectionView(long id, long bookingId, int attempt, BigDecimal actualQuantity,
                                 BigDecimal acceptedQuantity, BigDecimal moisturePercent,
                                 Map<String, BigDecimal> observations, String grade, String decision, String remarks,
                                 Instant inspectedAt) {
        public static InspectionView from(Inspection i) {
            return new InspectionView(i.id(), i.bookingId(), i.attempt(), i.actualQuantity().value(),
                    i.acceptedQuantity().value(), i.moisturePercent(), i.observations(), i.grade(), i.decision().name(),
                    i.remarks(), i.inspectedAt());
        }
    }

    public record BookingView(long id, String reference, String status, LocalDate slotDate, LocalTime startTime,
                              LocalTime endTime, BigDecimal declaredQuantity, CentreRef centre, CropRef crop,
                              FarmerRef farmer, QueueRef queue, InspectionView inspection, Instant createdAt) {
        public static BookingView from(BookingSummary s) {
            var b = s.booking();
            return new BookingView(b.id(), b.reference(), b.status().name(), b.slotDate(), s.slot().startTime(),
                    s.slot().endTime(), b.declaredQuantity().value(),
                    new CentreRef(s.centre().id(), s.centre().code(), s.centre().name()),
                    new CropRef(s.crop().id(), s.crop().name(), s.crop().unit().name(), s.crop().qualityParameters()),
                    s.farmer().map(f -> new FarmerRef(f.farmerCode(), f.name(), f.mobile(), f.village(), f.district())).orElse(null),
                    s.queue().map(QueueRef::from).orElse(null),
                    s.inspection().map(InspectionView::from).orElse(null),
                    b.createdAt());
        }
    }

    public record HistoryView(String fromStatus, String toStatus, String actorName, String reason, Instant changedAt) {
    }

    public record ActionsView(boolean canCancel, LocalDateTime cancelDeadline, boolean canCheckIn,
                              boolean canMarkNoShow, boolean canInspect) {
        public static ActionsView from(Actions a) {
            return new ActionsView(a.canCancel(), a.cancelDeadline(), a.canCheckIn(), a.canMarkNoShow(), a.canInspect());
        }
    }

    public record BookingDetailView(BookingView booking, List<HistoryView> history, ActionsView actions) {
        public static BookingDetailView from(BookingDetails d) {
            return new BookingDetailView(BookingView.from(d.summary()),
                    d.history().stream().map(h -> new HistoryView(
                            h.change().from() == null ? null : h.change().from().name(), h.change().to().name(),
                            h.actorName(), h.change().reason(), h.change().changedAt())).toList(),
                    ActionsView.from(d.actions()));
        }
    }

    public record QueueRowView(QueueRef entry, BookingView booking) {
    }

    public record DaySummaryView(LocalDate date, Map<String, Long> bookings, Map<String, Long> queue) {
        public static DaySummaryView from(DaySummary s) {
            Map<String, Long> b = new java.util.LinkedHashMap<>();
            s.bookings().forEach((k, v) -> b.put(k.name(), v));
            Map<String, Long> q = new java.util.LinkedHashMap<>();
            s.queue().forEach((k, v) -> q.put(k.name(), v));
            return new DaySummaryView(s.date(), b, q);
        }
    }

    public record InspectionRequest(Long bookingId, BigDecimal actualQuantity, BigDecimal acceptedQuantity,
                                    Map<String, BigDecimal> observations, String grade, String decision,
                                    String remarks) {
    }
}
