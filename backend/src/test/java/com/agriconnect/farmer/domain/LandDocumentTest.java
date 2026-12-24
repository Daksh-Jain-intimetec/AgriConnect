package com.agriconnect.farmer.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.agriconnect.shared.domain.ValidationException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class LandDocumentTest {

    @Test
    void theTypeComesFromTheFileContents() {
        assertEquals("application/pdf", LandDocument.detectType("%PDF-1.7 ...".getBytes(StandardCharsets.US_ASCII)));
        assertEquals("image/jpeg", LandDocument.detectType(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0}));
        assertEquals("image/png", LandDocument.detectType(new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A,
                '\n', 0}));
    }

    @Test
    void otherFilesAreRefusedWhateverTheyAreCalled() {
        assertThrows(ValidationException.class,
                () -> LandDocument.detectType("<html><script>".getBytes(StandardCharsets.US_ASCII)));
        assertThrows(ValidationException.class, () -> LandDocument.detectType(new byte[] {'M', 'Z', 0, 0}));
        assertThrows(ValidationException.class, () -> LandDocument.detectType(new byte[0]));
        byte[] tooBig = new byte[(int) LandDocument.MAX_BYTES + 1];
        tooBig[0] = '%';
        assertThrows(ValidationException.class, () -> LandDocument.detectType(tooBig));
    }

    @Test
    void displayNamesLoseFoldersAndControlCharacters() {
        assertEquals("deed.pdf", LandDocument.safeName("C:\\\\Users\\\\x\\\\..\\\\deed.pdf", "application/pdf"));
        assertEquals("deed.pdf", LandDocument.safeName("../../etc/deed.pdf", "application/pdf"));
        assertEquals("a b.jpg", LandDocument.safeName("a\u0000 b.jpg", "image/jpeg"));
        assertEquals("document.png", LandDocument.safeName("  ", "image/png"));
    }
}
