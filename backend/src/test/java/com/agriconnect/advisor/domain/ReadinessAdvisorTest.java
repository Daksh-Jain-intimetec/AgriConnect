package com.agriconnect.advisor.domain;

import static com.agriconnect.advisor.domain.AdvisorFixtures.context;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ReadinessAdvisorTest {

    private static final String GODOWN = "Warehouse or covered godown";
    private final ReadinessAdvisor advisor = ReadinessAdvisor.standard();

    @Test
    void idealProduceWithStrongEvidenceIsLikely() {
        var result = advisor.assess(context("12", 5, GODOWN, 200, 190));
        assertTrue(result.score() >= 90, "score " + result.score());
        assertEquals(AcceptanceBand.LIKELY, result.band());
        assertFalse(result.lowConfidence());
        assertTrue(result.actions().isEmpty());
    }

    @Test
    void lowEvidenceIsNeverShownAsLikely() {
        var result = advisor.assess(context("12", 5, GODOWN, 0, 0));
        assertTrue(result.lowConfidence());
        assertEquals(AcceptanceBand.UNCERTAIN, result.band());
    }

    @Test
    void wetStaleProduceInTheOpenIsUnlikelyAndSaysWhatToDo() {
        var result = advisor.assess(context("19", 110, "Open field", 200, 60));
        assertEquals(AcceptanceBand.UNLIKELY, result.band());
        assertTrue(result.actions().stream().anyMatch(a -> a.startsWith("Dry the produce to 14%")));
        assertEquals(MoistureBand.SLIGHTLY_ABOVE, result.moistureBand());
    }

    @Test
    void moistureFallsLinearlyToZeroAtTheLimit() {
        var rules = AdvisorFixtures.wheat();
        var at17 = new MoistureFactor().score(context("17", 5, GODOWN, 200, 190));
        var at20 = new MoistureFactor().score(context("20", 5, GODOWN, 200, 190));
        assertEquals(0, new BigDecimal("20.00").compareTo(at17.points()), "half of 40 points");
        assertEquals(0, BigDecimal.ZERO.compareTo(at20.points()));
        assertEquals(40, rules.weights().moisture());
    }

    @Test
    void theSameInputAlwaysGivesTheSameResult() {
        var first = advisor.assess(context("15.5", 45, "Covered shed", 40, 30));
        for (int i = 0; i < 20; i++) {
            assertEquals(first, advisor.assess(context("15.5", 45, "Covered shed", 40, 30)));
        }
    }

    @Test
    void topFactorsAreTheThreeThatMovedTheScoreMost() {
        var result = advisor.assess(context("19", 5, GODOWN, 200, 190));
        assertEquals(ReadinessAdvisor.TOP_FACTORS, result.topFactors().size());
        assertEquals(MoistureFactor.CODE, result.topFactors().get(0));
    }
}
