package com.agriconnect.advisor.domain;

import static com.agriconnect.advisor.domain.AdvisorFixtures.context;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agriconnect.shared.domain.Quantity;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SlotRankerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 9);
    private final SlotRanker ranker = new SlotRanker(ReadinessAdvisor.standard());

    private static SlotCandidate slot(long id, int daysAhead, String remaining, WaitBand wait) {
        return new SlotCandidate(id, TODAY.plusDays(daysAhead), LocalTime.of(9, 0), LocalTime.of(11, 0),
                Quantity.of(remaining), wait);
    }

    @Test
    void prefersRoomAndShortWaits() {
        var ranked = ranker.rank(context("12", 5, "Covered shed", 200, 190), Quantity.of("50"), TODAY, List.of(
                slot(1, 1, "20", WaitBand.LOW), slot(2, 1, "100", WaitBand.HIGH), slot(3, 1, "100", WaitBand.LOW)));
        assertEquals(List.of(3L, 2L, 1L), ranked.stream().map(RankedSlot::slotId).toList());
        assertEquals(1, ranked.get(0).rank());
        assertTrue(ranked.get(2).note().startsWith("only 20"));
    }

    @Test
    void laterSlotsCountTheExtraDaysSinceHarvest() {
        var ranked = ranker.rank(context("12", 29, "Covered shed", 200, 190), Quantity.of("10"), TODAY, List.of(
                slot(1, 20, "100", WaitBand.LOW), slot(2, 0, "100", WaitBand.LOW)));
        assertEquals(2L, ranked.get(0).slotId());
        assertEquals(49, ranked.get(1).daysSinceHarvestAtArrival());
    }

    @Test
    void returnsAtMostTenAndTiesGoToTheEarlierSlot() {
        List<SlotCandidate> many = new ArrayList<>();
        for (int i = 14; i >= 1; i--) {
            many.add(slot(i, 0, "100", WaitBand.LOW));
        }
        var ranked = ranker.rank(context("12", 5, "Covered shed", 200, 190), Quantity.of("10"), TODAY, many);
        assertEquals(SlotRanker.MAX_RANKED, ranked.size());
        assertEquals(1L, ranked.get(0).slotId());
    }
}
