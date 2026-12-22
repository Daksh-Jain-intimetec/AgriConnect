package com.agriconnect.reporting.domain;

import java.util.List;

/**
 * Our own CSV writer (section 11.1: no report libraries). Fields are quoted when they contain a comma, quote or line
 * break, and quotes are doubled (RFC 4180). Text that a spreadsheet would run as a formula (starting with =, +, -,
 * @, tab or carriage return) is prefixed with an apostrophe, so an exported file cannot run anything when opened.
 */
public final class CsvWriter {

    private static final String LINE_END = "\r\n";

    private CsvWriter() {
    }

    public static String write(List<String> header, List<List<Object>> rows) {
        StringBuilder sb = new StringBuilder();
        appendRow(sb, header.stream().map(Object.class::cast).toList());
        for (List<Object> row : rows) {
            appendRow(sb, row);
        }
        return sb.toString();
    }

    static void appendRow(StringBuilder sb, List<Object> values) {
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escape(values.get(i)));
        }
        sb.append(LINE_END);
    }

    public static String escape(Object value) {
        if (value == null) {
            return "";
        }
        String text = value.toString();
        if (!(value instanceof Number) && !text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }
        boolean quote = text.indexOf(',') >= 0 || text.indexOf('"') >= 0 || text.indexOf('\n') >= 0
                || text.indexOf('\r') >= 0;
        return quote ? '"' + text.replace("\"", "\"\"") + '"' : text;
    }
}
