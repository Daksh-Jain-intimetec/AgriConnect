package com.agriconnect.reporting.domain;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Writes one-sheet Excel (.xlsx) workbooks with the JDK only: an .xlsx file is a zip of XML parts (ECMA-376).
 * The header row is bold, frozen and filterable; numbers stay numbers and dates are real Excel dates. Text is
 * written as inline strings, never as formulas, so a value such as "=HYPERLINK(...)" is shown, not run.
 */
public final class XlsxWriter {

    public static final String CONTENT_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private static final int STYLE_HEADER = 1;
    private static final int STYLE_DATE = 2;
    private static final int STYLE_DATE_TIME = 3;
    private static final int STYLE_NUMBER = 4;
    private static final LocalDate EXCEL_EPOCH = LocalDate.of(1899, 12, 30);
    private static final int MAX_CELL_TEXT = 32_767;

    private XlsxWriter() {
    }

    public static byte[] write(String sheetName, List<String> header, List<List<Object>> rows) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes, StandardCharsets.UTF_8)) {
            put(zip, "[Content_Types].xml", CONTENT_TYPES);
            put(zip, "_rels/.rels", ROOT_RELS);
            put(zip, "xl/workbook.xml", workbook(sheetName));
            put(zip, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS);
            put(zip, "xl/styles.xml", STYLES);
            put(zip, "xl/worksheets/sheet1.xml", sheet(header, rows));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    static String sheet(List<String> header, List<List<Object>> rows) {
        StringBuilder sb = new StringBuilder(64 * (rows.size() + 1) * Math.max(1, header.size()));
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
                .append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
                .append("<sheetViews><sheetView workbookViewId=\"0\"><pane ySplit=\"1\" topLeftCell=\"A2\" ")
                .append("activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews>")
                .append("<cols>");
        for (int c = 0; c < header.size(); c++) {
            sb.append("<col min=\"").append(c + 1).append("\" max=\"").append(c + 1).append("\" width=\"")
                    .append(width(header.get(c), rows, c)).append("\" customWidth=\"1\"/>");
        }
        sb.append("</cols><sheetData>");
        appendRow(sb, 1, header.stream().map(h -> (Object) h).toList(), true);
        for (int r = 0; r < rows.size(); r++) {
            appendRow(sb, r + 2, rows.get(r), false);
        }
        sb.append("</sheetData>");
        if (!header.isEmpty()) {
            sb.append("<autoFilter ref=\"A1:").append(column(header.size() - 1)).append(rows.size() + 1).append("\"/>");
        }
        sb.append("</worksheet>");
        return sb.toString();
    }

    private static void appendRow(StringBuilder sb, int rowNumber, List<Object> values, boolean header) {
        sb.append("<row r=\"").append(rowNumber).append("\">");
        for (int c = 0; c < values.size(); c++) {
            Object value = values.get(c);
            if (value == null) {
                continue;
            }
            String ref = column(c) + rowNumber;
            if (header) {
                text(sb, ref, value.toString(), STYLE_HEADER);
            } else if (value instanceof BigDecimal number) {
                sb.append("<c r=\"").append(ref).append("\" s=\"").append(STYLE_NUMBER).append("\"><v>")
                        .append(number.toPlainString()).append("</v></c>");
            } else if (value instanceof Number number) {
                sb.append("<c r=\"").append(ref).append("\"><v>").append(number).append("</v></c>");
            } else if (value instanceof LocalDateTime dateTime) {
                double serial = ChronoUnit.DAYS.between(EXCEL_EPOCH, dateTime.toLocalDate())
                        + dateTime.toLocalTime().toSecondOfDay() / 86_400.0;
                sb.append("<c r=\"").append(ref).append("\" s=\"").append(STYLE_DATE_TIME).append("\"><v>")
                        .append(serial).append("</v></c>");
            } else if (value instanceof LocalDate date) {
                sb.append("<c r=\"").append(ref).append("\" s=\"").append(STYLE_DATE).append("\"><v>")
                        .append(ChronoUnit.DAYS.between(EXCEL_EPOCH, date)).append("</v></c>");
            } else {
                text(sb, ref, value.toString(), 0);
            }
        }
        sb.append("</row>");
    }

    private static void text(StringBuilder sb, String ref, String value, int style) {
        sb.append("<c r=\"").append(ref).append("\" t=\"inlineStr\"");
        if (style != 0) {
            sb.append(" s=\"").append(style).append('"');
        }
        sb.append("><is><t xml:space=\"preserve\">").append(escape(value)).append("</t></is></c>");
    }

    /** XML-escapes text and drops characters XML 1.0 cannot carry. */
    static String escape(String value) {
        String text = value.length() > MAX_CELL_TEXT ? value.substring(0, MAX_CELL_TEXT) : value;
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                default -> {
                    if (ch == '\t' || ch == '\n' || ch == '\r' || ch >= 0x20 && ch != 0xFFFE && ch != 0xFFFF) {
                        out.append(ch);
                    }
                }
            }
        }
        return out.toString();
    }

    /** 0 -> A, 25 -> Z, 26 -> AA. */
    static String column(int index) {
        StringBuilder name = new StringBuilder();
        int n = index + 1;
        while (n > 0) {
            int rem = (n - 1) % 26;
            name.insert(0, (char) ('A' + rem));
            n = (n - 1) / 26;
        }
        return name.toString();
    }

    private static int width(String header, List<List<Object>> rows, int column) {
        int longest = header.length();
        int sample = Math.min(rows.size(), 200);
        for (int r = 0; r < sample; r++) {
            List<Object> row = rows.get(r);
            Object v = column < row.size() ? row.get(column) : null;
            int len = v instanceof LocalDateTime ? 16 : v instanceof LocalDate ? 10 : v == null ? 0
                    : v.toString().length();
            longest = Math.max(longest, len);
        }
        return Math.min(60, longest + 3);
    }

    private static String workbook(String sheetName) {
        String safe = sheetName.replaceAll("[\\[\\]:*?/\\\\]", " ");
        safe = safe.length() > 31 ? safe.substring(0, 31) : safe;
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
                + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                + "<sheets><sheet name=\"" + escape(safe) + "\" sheetId=\"1\" r:id=\"rId1\"/></sheets>"
                + "<definedNames><definedName name=\"_xlnm._FilterDatabase\" localSheetId=\"0\" hidden=\"1\"/>"
                + "</definedNames></workbook>";
    }

    private static void put(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static final String CONTENT_TYPES = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
            + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
            + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
            + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
            + "<Override PartName=\"/xl/workbook.xml\" "
            + "ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
            + "<Override PartName=\"/xl/worksheets/sheet1.xml\" "
            + "ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
            + "<Override PartName=\"/xl/styles.xml\" "
            + "ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>"
            + "</Types>";

    private static final String ROOT_RELS = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
            + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
            + "<Relationship Id=\"rId1\" "
            + "Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" "
            + "Target=\"xl/workbook.xml\"/></Relationships>";

    private static final String WORKBOOK_RELS = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
            + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
            + "<Relationship Id=\"rId1\" "
            + "Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" "
            + "Target=\"worksheets/sheet1.xml\"/>"
            + "<Relationship Id=\"rId2\" "
            + "Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" "
            + "Target=\"styles.xml\"/></Relationships>";

    /** Styles: 0 normal, 1 bold header on light green, 2 date, 3 date and time, 4 number with 2 decimals. */
    private static final String STYLES = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
            + "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
            + "<numFmts count=\"2\"><numFmt numFmtId=\"164\" formatCode=\"dd-mmm-yyyy\"/>"
            + "<numFmt numFmtId=\"165\" formatCode=\"dd-mmm-yyyy hh:mm\"/></numFmts>"
            + "<fonts count=\"2\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font>"
            + "<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts>"
            + "<fills count=\"3\"><fill><patternFill patternType=\"none\"/></fill>"
            + "<fill><patternFill patternType=\"gray125\"/></fill>"
            + "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFE3EFE6\"/><bgColor indexed=\"64\"/>"
            + "</patternFill></fill></fills>"
            + "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>"
            + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
            + "<cellXfs count=\"5\">"
            + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"
            + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\"/>"
            + "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"
            + "<xf numFmtId=\"165\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"
            + "<xf numFmtId=\"4\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"
            + "</cellXfs>"
            + "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>"
            + "</styleSheet>";
}
