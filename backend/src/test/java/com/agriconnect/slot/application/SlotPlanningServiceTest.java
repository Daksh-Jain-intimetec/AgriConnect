package com.agriconnect.slot.application;

import static com.agriconnect.support.OperationsFixture.TODAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.agriconnect.centre.domain.CentreCrop;
import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropUnit;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.slot.domain.SlotPlan;
import com.agriconnect.slot.domain.SlotStatus;
import com.agriconnect.slot.domain.TimeWindow;
import com.agriconnect.support.OperationsFixture;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class SlotPlanningServiceTest {

    private final OperationsFixture f = new OperationsFixture();

    private static SlotPlan week() {
        return new SlotPlan(TODAY, TODAY.plusDays(6), EnumSet.allOf(DayOfWeek.class),
                List.of(new TimeWindow(LocalTime.of(8, 0), LocalTime.of(10, 0)),
                        new TimeWindow(LocalTime.of(14, 0), LocalTime.of(16, 0))),
                new BigDecimal("200"));
    }

    @Test
    void planSkipsStartedAndExistingWindows() {
        var first = f.planning.plan(f.manager, f.centreId, f.wheatId, week());
        // 7 days x 2 windows, but 08:00 today has already started at 09:00.
        assertEquals(13, first.created());
        assertEquals(1, first.skipped());

        var again = f.planning.plan(f.manager, f.centreId, f.wheatId, week());
        assertEquals(0, again.created());
        assertEquals(14, again.skipped());
    }

    @Test
    void onlyAcceptedCropsAtTheirOwnCentre() {
        long rice = f.crops.save(Crop.create("RICE", "Rice", CropUnit.QUINTAL, List.of())).id();
        assertEquals("CROP_NOT_ACCEPTED", assertThrows(ConflictException.class,
                () -> f.planning.plan(f.manager, f.centreId, rice, week())).code());
        assertThrows(ForbiddenException.class, () -> f.planning.plan(f.officer, f.centreId, f.wheatId, week()));
        assertThrows(ForbiddenException.class, () -> f.planning.plan(f.manager, f.otherCentreId, f.wheatId, week()));
        f.centreCrops.save(new CentreCrop(1L, f.centreId, f.wheatId, false), f.admin.userId());
        assertThrows(ConflictException.class, () -> f.planning.plan(f.manager, f.centreId, f.wheatId, week()));
    }

    @Test
    void capacityCloseAndRemoveRespectBookings() {
        var slot = f.slot(TODAY.plusDays(1), "10:00", "12:00", "100");
        f.bookingService.book(f.farmer, slot.id(), new BigDecimal("60"));

        assertThrows(ValidationException.class, () -> f.planning.changeCapacity(f.manager, f.centreId, slot.id(), new BigDecimal("50")));
        assertEquals(new BigDecimal("80.00"), f.planning.changeCapacity(f.manager, f.centreId, slot.id(), new BigDecimal("80")).capacity().value());
        assertEquals("SLOT_HAS_BOOKINGS", assertThrows(ConflictException.class,
                () -> f.planning.remove(f.manager, f.centreId, slot.id(), null)).code());
        assertEquals(SlotStatus.CLOSED, f.planning.close(f.manager, f.centreId, slot.id(), "Rain").status());
        assertEquals(SlotStatus.OPEN, f.planning.reopen(f.manager, f.centreId, slot.id()).status());
    }
}
