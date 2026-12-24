package com.agriconnect.reporting.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;

class XlsxWriterTest {

    private static Map<String, String> unzip(byte[] bytes) throws IOException {
        Map<String, String> parts = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                parts.put(entry.getName(), new String(zip.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        return parts;
    }

    @Test
    void aWorkbookHasTheRequiredParts() throws IOException {
        byte[] file = XlsxWriter.write("Bookings", List.of("A"), List.of());

        assertEquals('P', file[0]);
        assertEquals('K', file[1]);
        var parts = unzip(file);
        assertTrue(parts.keySet().containsAll(List.of("[Content_Types].xml", "_rels/.rels", "xl/workbook.xml",
                "xl/_rels/workbook.xml.rels", "xl/styles.xml", "xl/worksheets/sheet1.xml")));
        assertTrue(parts.get("xl/workbook.xml").contains("name=\"Bookings\""));
    }

    @Test
    void cellsKeepTheirTypes() throws IOException {
        List<List<Object>> rows = List.of(Arrays.asList("AC-1", new BigDecimal("12.50"), 3,
                LocalDate.of(2026, 12, 9), LocalDateTime.of(2026, 12, 9, 12, 0), null));
        String sheet = unzip(XlsxWriter.write("x", List.of("Ref", "Qty", "N", "Day", "At", "Empty"), rows))
                .get("xl/worksheets/sheet1.xml");

        assertTrue(sheet.contains("<c r=\"A2\" t=\"inlineStr\"><is><t xml:space=\"preserve\">AC-1</t></is></c>"));
        assertTrue(sheet.contains("<c r=\"B2\" s=\"4\"><v>12.50</v></c>"));
        assertTrue(sheet.contains("<c r=\"C2\"><v>3</v></c>"));
        assertTrue(sheet.contains("<c r=\"D2\" s=\"2\"><v>46365</v></c>"), sheet);
        assertTrue(sheet.contains("<c r=\"E2\" s=\"3\"><v>46365.5</v></c>"), sheet);
        assertFalse(sheet.contains("r=\"F2\""));
        assertTrue(sheet.contains("<autoFilter ref=\"A1:F2\"/>"));
        assertTrue(sheet.contains("state=\"frozen\""));
    }

    @Test
    void textIsEscapedAndNeverAFormula() throws IOException {
        String sheet = unzip(XlsxWriter.write("x", List.of("Farmer"),
                List.of(List.of("=HYPERLINK(\"http://x\")<b>&\u0001")))).get("xl/worksheets/sheet1.xml");

        assertTrue(sheet.contains("=HYPERLINK(&quot;http://x&quot;)&lt;b&gt;&amp;</t>"));
        assertFalse(sheet.contains("<f>"));
    }

    @Test
    void columnNamesRollOverAfterZ() {
        assertEquals("A", XlsxWriter.column(0));
        assertEquals("Z", XlsxWriter.column(25));
        assertEquals("AA", XlsxWriter.column(26));
        assertEquals("AZ", XlsxWriter.column(51));
    }
}
