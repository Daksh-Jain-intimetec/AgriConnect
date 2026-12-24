package com.agriconnect.farmer.domain;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.agriconnect.shared.domain.ConflictException;
import org.junit.jupiter.api.Test;

class OnboardingTest {

    @Test
    void theMobileComesFirstThenTheLand() {
        assertEquals("VERIFY_MOBILE", new Onboarding(true, false, false, 0, false, false).nextStep());
        assertEquals("ADD_LAND", new Onboarding(true, true, false, 0, false, false).nextStep());
        assertEquals("WAIT_FOR_LAND_REVIEW", new Onboarding(true, true, false, 1, false, true).nextStep());
        assertEquals("FIX_LAND", new Onboarding(true, true, false, 1, false, false).nextStep());
        assertNull(new Onboarding(true, true, false, 2, true, true).nextStep());
    }

    @Test
    void bookingIsBlockedWithTheReason() {
        var mobile = assertThrows(ConflictException.class,
                () -> new Onboarding(true, false, false, 1, true, false).requireCanBook());
        assertEquals("MOBILE_NOT_VERIFIED", mobile.code());
        var land = assertThrows(ConflictException.class,
                () -> new Onboarding(true, true, false, 1, false, true).requireCanBook());
        assertEquals("LAND_NOT_VERIFIED", land.code());
        var rejected = assertThrows(ConflictException.class,
                () -> new Onboarding(true, true, true, 1, true, false).requireCanBook());
        assertEquals("FARMER_REJECTED", rejected.code());
    }

    @Test
    void switchingVerificationOffLetsEveryoneBook() {
        assertDoesNotThrow(() -> new Onboarding(false, false, false, 0, false, false).requireCanBook());
    }

    @Test
    void farmerCodesArePaddedToFiveDigits() {
        assertEquals("KIS-00001", FarmerCode.of(1));
        assertEquals("KIS-12345", FarmerCode.of(12345));
        assertEquals("KIS-100000", FarmerCode.of(100000));
    }
}
