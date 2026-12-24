package com.agriconnect.otp.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class OtpCodesTest {

    private final OtpCodes codes = new OtpCodes("k".repeat(32).getBytes(StandardCharsets.UTF_8));

    @Test
    void codesAreSixDigitsIncludingLeadingZeros() {
        var random = new SplittableRandom(3);
        for (int i = 0; i < 200; i++) {
            assertTrue(OtpCodes.looksValid(OtpCodes.generate(random)));
        }
        assertFalse(OtpCodes.looksValid("12345"));
        assertFalse(OtpCodes.looksValid("12a456"));
    }

    @Test
    void theHashIsBoundToTheUser() {
        assertEquals(codes.hash(1, "123456"), codes.hash(1, " 123456 "));
        assertNotEquals(codes.hash(1, "123456"), codes.hash(2, "123456"));
        assertEquals(64, codes.hash(1, "000000").length());
    }

    @Test
    void aShortKeyIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new OtpCodes(new byte[8]));
    }

    @Test
    void mobilesAreMaskedForMessages() {
        assertEquals("98******10", OtpCodes.mask("9876543210"));
    }
}
