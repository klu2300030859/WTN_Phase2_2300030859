package com.payroll.common;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Simple RFC-4180 CSV builder with formula-injection protection for safe spreadsheet export.
 */
public final class CsvUtil {

    private CsvUtil() {
    }

    public static byte[] buildCsv(List<String> headers, List<List<Object>> rows) {
        StringBuilder sb = new StringBuilder();
        appendRow(sb, headers.stream().map(h -> (Object) h).toList());
        for (List<Object> row : rows) {
            appendRow(sb, row);
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void appendRow(StringBuilder sb, List<Object> values) {
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(escape(values.get(i)));
        }
        sb.append("\r\n");
    }

    private static String escape(Object raw) {
        if (raw == null) return "";
        String value = String.valueOf(raw);
        if (!value.isEmpty()) {
            char first = value.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                value = "'" + value;
            }
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
