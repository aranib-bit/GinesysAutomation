package com.gsl.utils.list;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * Generic, UI-agnostic checks over values read from a list grid: "every row matches a filter",
 * "rows are ordered by one or more keys". Pure Java — takes plain strings, comparators and
 * predicates only (no Selenium, no domain types), so it is reusable for any list and unit-testable.
 *
 * <p>Each check returns {@code null} when it holds, otherwise a human-readable description of the
 * first violation, so callers decide how to assert/report.
 */
public final class ListAssertions {

    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("dd-MMM-yyyy"),
            DateTimeFormatter.ofPattern("dd MMM yyyy"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd"));

    private ListAssertions() {
    }

    /** Case-insensitive text order. */
    public static final Comparator<String> TEXT = Comparator.comparing(
            (String s) -> s == null ? "" : s.trim().toLowerCase());

    /** Date order (first matching known format); a value no format parses falls back to text order. */
    public static final Comparator<String> DATE = (a, b) -> {
        LocalDate da = parseDate(a);
        LocalDate db = parseDate(b);
        return (da != null && db != null) ? da.compareTo(db) : TEXT.compare(a, b);
    };

    /** Numeric order ignoring thousands separators; unparseable values fall back to text order. */
    public static final Comparator<String> NUMBER = (a, b) -> {
        try {
            return new java.math.BigDecimal(a.replace(",", "").trim())
                    .compareTo(new java.math.BigDecimal(b.replace(",", "").trim()));
        } catch (RuntimeException e) {
            return TEXT.compare(a, b);
        }
    };

    public static LocalDate parseDate(String value) {
        if (value == null) return null;
        String v = value.trim();
        if (v.length() > 10 && Character.isDigit(v.charAt(0))) {
            v = v.split("\\s+(?=\\d{1,2}:)")[0].trim();
        }
        for (DateTimeFormatter f : DATE_FORMATS) {
            try {
                return LocalDate.parse(v, f);
            } catch (RuntimeException ignored) {
                // try next format
            }
        }
        return null;
    }

    /** How two cell values are compared: trimmed case-insensitive text, calendar date, or decimal number. */
    public enum Kind { TEXT, DATE, NUMBER }

    /**
     * Whether an expected value from the data source (any type, {@code null} allowed) equals what the grid
     * rendered. {@code null}/blank on one side equals blank on the other; dates compare by calendar day,
     * numbers by value (so "1,200.50" equals 1200.5), text trimmed and case-insensitively.
     */
    public static boolean valuesEqual(Kind kind, Object expected, String actual) {
        String exp = expected == null ? "" : expected.toString().trim();
        String act = actual == null ? "" : actual.trim();
        if (exp.isEmpty() || act.isEmpty()) return exp.isEmpty() && act.isEmpty();
        switch (kind) {
            case DATE: {
                LocalDate e = expected instanceof java.sql.Timestamp ts ? ts.toLocalDateTime().toLocalDate()
                        : expected instanceof java.sql.Date d ? d.toLocalDate()
                        : expected instanceof java.time.LocalDateTime ldt ? ldt.toLocalDate()
                        : expected instanceof LocalDate ld ? ld : parseDate(exp);
                LocalDate a = parseDate(act);
                return e != null && a != null ? e.equals(a) : exp.equalsIgnoreCase(act);
            }
            case NUMBER:
                try {
                    return new java.math.BigDecimal(exp.replace(",", "")).compareTo(new java.math.BigDecimal(act.replace(",", ""))) == 0;
                } catch (NumberFormatException e) {
                    return exp.equalsIgnoreCase(act);
                }
            default:
                return exp.equalsIgnoreCase(act);
        }
    }

    /** Every value satisfies {@code predicate}. */
    public static String allMatch(List<String> values, Predicate<String> predicate, String what) {
        for (int i = 0; i < values.size(); i++) {
            if (!predicate.test(values.get(i))) {
                return "Row " + (i + 1) + " value [" + values.get(i) + "] does not satisfy: " + what;
            }
        }
        return null;
    }

    /** Values are monotonic in the given direction under {@code comparator} (blanks ignored). */
    public static String sorted(List<String> values, Comparator<String> comparator, boolean ascending) {
        String prev = null;
        int prevIdx = -1;
        for (int i = 0; i < values.size(); i++) {
            String cur = values.get(i);
            if (cur == null || cur.isBlank()) continue;
            if (prev != null) {
                int c = comparator.compare(prev, cur);
                if (ascending ? c > 0 : c < 0) {
                    return "Row " + (prevIdx + 1) + " [" + prev + "] then row " + (i + 1) + " [" + cur
                            + "] breaks " + (ascending ? "ascending" : "descending") + " order";
                }
            }
            prev = cur;
            prevIdx = i;
        }
        return null;
    }

    /**
     * Rows (each a list of key cells, in key-priority order) are ordered lexicographically by the
     * given per-key comparators/directions — i.e. multi-column sort priority 1, 2, 3. Rows with a
     * blank cell in a key are skipped for that comparison (null placement is DB-specific).
     */
    public static String multiSorted(List<List<String>> rows, List<Comparator<String>> comparators,
                                     List<Boolean> ascending) {
        for (int r = 1; r < rows.size(); r++) {
            List<String> prev = rows.get(r - 1);
            List<String> cur = rows.get(r);
            for (int k = 0; k < comparators.size(); k++) {
                String a = prev.get(k);
                String b = cur.get(k);
                if (a == null || a.isBlank() || b == null || b.isBlank()) break;
                int c = comparators.get(k).compare(a, b);
                if (c == 0) continue;
                if (ascending.get(k) ? c > 0 : c < 0) {
                    return "Rows " + r + " and " + (r + 1) + " break sort key " + (k + 1) + " ("
                            + (ascending.get(k) ? "asc" : "desc") + "): [" + a + "] vs [" + b + "]";
                }
                break;
            }
        }
        return null;
    }
}
