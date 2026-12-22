package com.agriconnect.reporting.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class CsvWriterTest {

    @Test
    void quotesCommasQuotesAndLineBreaks() {
        assertEquals("\"Kurnool, AP\"", CsvWriter.escape("Kurnool, AP"));
        assertEquals("\"6\"\" bags\"", CsvWriter.escape("6\" bags"));
        assertEquals("\"two\nlines\"", CsvWriter.escape("two\nlines"));
        assertEquals("", CsvWriter.escape(null));
    }

    @Test
    void neutralisesSpreadsheetFormulas() {
        assertEquals("'=1+1", CsvWriter.escape("=1+1"));
        assertEquals("\"'=HYPERLINK(\"\"x\"\")\"", CsvWriter.escape("=HYPERLINK(\"x\")"));
        assertEquals("'+91 900", CsvWriter.escape("+91 900"));
        assertEquals("'@SUM(A1)", CsvWriter.escape("@SUM(A1)"));
        assertEquals("'-5", CsvWriter.escape("-5"));
    }

    @Test
    void leavesRealNumbersAlone() {
        assertEquals("-5.25", CsvWriter.escape(new BigDecimal("-5.25")));
    }

    @Test
    void writesHeaderAndRowsWithWindowsLineEnds() {
        String csv = CsvWriter.write(List.of("Reference", "Qty"),
                List.of(Arrays.asList("AC-1", new BigDecimal("50")), Arrays.asList("AC-2", null)));
        assertEquals("Reference,Qty\r\nAC-1,50\r\nAC-2,\r\n", csv);
    }
}
