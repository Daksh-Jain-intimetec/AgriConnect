package com.agriconnect.slot.web;

import com.agriconnect.advisor.web.AiStatusView;
import com.agriconnect.centre.web.CentreDtos.RateView;
import com.agriconnect.slot.application.SlotDirectoryService.CentreOption;
import com.agriconnect.slot.application.SlotDirectoryService.SlotOption;
import com.agriconnect.slot.domain.Slot;
import com.agriconnect.slot.domain.SlotPlan;
import com.agriconnect.slot.domain.TimeWindow;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;

/** Request and response bodies for slot planning and the farmer-facing slot directory. */
public final class SlotDtos {

    private SlotDtos() {
    }

    public record SlotView(long id, long centreId, long cropId, LocalDate date, LocalTime startTime, LocalTime endTime,
                           BigDecimal capacity, BigDecimal reserved, BigDecimal remaining, String status) {
        public static SlotView from(Slot slot) {
            return new SlotView(slot.id(), slot.centreId(), slot.cropId(), slot.date(), slot.startTime(),
                    slot.endTime(), slot.capacity().value(), slot.reserved().value(), slot.remaining().value(),
                    slot.status().name());
        }
    }

    public record WindowRequest(LocalTime start, LocalTime end) {
    }

    public record PlanRequest(Long cropId, LocalDate from, LocalDate to, List<DayOfWeek> weekdays,
                              List<WindowRequest> windows, BigDecimal capacity) {
        public SlotPlan toPlan() {
            var days = weekdays == null ? new HashSet<DayOfWeek>() : new HashSet<>(weekdays);
            days.remove(null);
            List<TimeWindow> times = windows == null ? List.of()
                    : windows.stream().map(w -> w == null ? null : new TimeWindow(w.start(), w.end())).toList();
            return new SlotPlan(from, to, days, times, capacity);
        }
    }

    public record PlanResultView(int created, int skipped) {
    }

    public record CapacityRequest(BigDecimal capacity) {
    }

    public record ReasonRequest(String reason) {
    }

    public record CentreOptionView(long centreId, String code, String name, String district, String place,
                                   String address,
                                   long cropId, String cropName, String unit, RateView currentRate, int openSlots,
                                   LocalDate nextSlotDate, AiStatusView ai) {
        public static CentreOptionView from(CentreOption option, LocalDate today, AiStatusView ai) {
            var c = option.centre();
            return new CentreOptionView(c.id(), c.code(), c.name(), c.district(), c.location().label(), c.address(),
                    option.crop().id(),
                    option.crop().name(), option.crop().unit().name(),
                    option.currentRate().map(r -> RateView.from(r, today)).orElse(null), option.openSlots(),
                    option.nextSlotDate().orElse(null), ai);
        }
    }

    public record SlotOptionView(long slotId, LocalDate date, LocalTime startTime, LocalTime endTime,
                                 BigDecimal remaining, BigDecimal ratePerUnit, RateView rate) {
        public static SlotOptionView from(SlotOption option, LocalDate today) {
            Slot s = option.slot();
            return new SlotOptionView(s.id(), s.date(), s.startTime(), s.endTime(), s.remaining().value(),
                    option.rate().ratePerUnit(), RateView.from(option.rate(), today));
        }
    }
}
