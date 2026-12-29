package com.comsats.lostandfound.util;

import java.util.ArrayList;
import java.util.List;

/**
 * Small CSV reader/writer helpers.
 *
 * <p>Descriptions typed by students can contain commas and quotation marks,
 * so fields are quoted when needed and the parser understands quoted fields.
 * This is the string-handling part of the project: loops, conditionals,
 * {@code charAt}, {@code trim}, {@code replace} and {@code StringBuilder}.</p>
 */
public final class CsvUtil {

    private CsvUtil() {
        // Utility class: no objects needed.
    }

    /** Joins fields into one CSV line, quoting fields that need it. */
    public static String toLine(String... fields) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                line.append(',');
            }
            line.append(escape(fields[i]));
        }
        return line.toString();
    }

    /**
     * Like {@link #toLine} but for files a person opens in a spreadsheet:
     * a field starting with =, +, - or @ is prefixed with an apostrophe so
     * Excel/Sheets cannot run it as a formula (CSV injection). Storage files
     * keep using toLine so saved records round-trip unchanged.
     */
    public static String toExportLine(String... fields) {
        String[] safe = new String[fields.length];
        for (int i = 0; i < fields.length; i++) {
            String value = fields[i] == null ? "" : fields[i].trim();
            safe[i] = !value.isEmpty() && "=+-@".indexOf(value.charAt(0)) >= 0
                    ? "'" + value : fields[i];
        }
        return toLine(safe);
    }

    /** Quotes one field if it contains a comma, quote or new line. */
    public static String escape(String field) {
        if (field == null) {
            return "";
        }
        String value = field.replace("\r", " ").replace("\n", " ").trim();
        if (value.contains(",") || value.contains("\"")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    /** Splits one CSV line back into fields, honouring quoted sections. */
    public static List<String> parseLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean insideQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (insideQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++; // skip the second quote of the escaped pair
                    } else {
                        insideQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                insideQuotes = true;
            } else if (c == ',') {
                fields.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString().trim());
        return fields;
    }
}
