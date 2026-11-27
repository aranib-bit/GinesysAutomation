package com.gsl.reports;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders a list-screen validation (grid vs expected data) into the Extent report as explicit
 * tables — what was applied, where the expected data came from, expected vs actual total, and a
 * row-by-row expected-vs-actual comparison — and returns the mismatches so the caller decides how
 * to assert. Generic: takes plain strings/lists only, so any list screen can use it.
 */
public final class ListValidationReporter {

    /** Rows shown in the comparison table when everything matches; mismatching rows are always shown. */
    private static final int MAX_MATCHING_ROWS_SHOWN = 25;

    /** One validated scenario: expected data (from a DB/in-memory oracle) against what the grid showed. */
    public record Validation(
            String title,
            String applied,
            String expectedSource,
            String expectedSql,
            long expectedTotal,
            long actualTotal,
            List<String> columnHeaders,
            List<List<String>> expectedRows,
            List<List<String>> actualRows,
            List<List<Boolean>> cellMatches) { }

    private ListValidationReporter() {
    }

    /** Logs the validation and returns human-readable mismatches (empty when expected == actual). */
    public static List<String> report(Validation v) {
        List<String> mismatches = new ArrayList<>();
        if (v.expectedTotal() != v.actualTotal()) {
            mismatches.add("Total rows: expected " + v.expectedTotal() + " but grid shows " + v.actualTotal());
        }
        int rows = Math.max(v.expectedRows().size(), v.actualRows().size());
        List<Integer> badRows = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            if (r >= v.expectedRows().size()) {
                mismatches.add("Row " + (r + 1) + ": grid shows an extra row " + v.actualRows().get(r));
                badRows.add(r);
            } else if (r >= v.actualRows().size()) {
                mismatches.add("Row " + (r + 1) + ": expected " + v.expectedRows().get(r) + " but the grid has no such row");
                badRows.add(r);
            } else {
                for (int c = 0; c < v.columnHeaders().size(); c++) {
                    if (!v.cellMatches().get(r).get(c)) {
                        mismatches.add("Row " + (r + 1) + " [" + v.columnHeaders().get(c) + "]: expected \""
                                + v.expectedRows().get(r).get(c) + "\" but grid shows \"" + v.actualRows().get(r).get(c) + "\"");
                        if (!badRows.contains(r)) badRows.add(r);
                    }
                }
            }
        }

        boolean ok = mismatches.isEmpty();
        ReportLogger.infoLabeledTable("List validation — " + v.title(), new String[][]{
                {"Check", "Value"},
                {"Applied in the UI", v.applied()},
                {"Expected data source", v.expectedSource()},
                {"Total rows — expected", String.valueOf(v.expectedTotal())},
                {"Total rows — grid footer", String.valueOf(v.actualTotal())},
                {"Rows compared (cells)", rows + " rows x " + v.columnHeaders().size() + " columns"},
                {"Mismatches", String.valueOf(mismatches.size())},
                {"Verdict", ok ? "PASS — grid equals expected data" : "FAIL — grid differs from expected data"}});
        if (v.expectedSql() != null && !v.expectedSql().isBlank()) {
            ReportLogger.db("Expected-data query: " + v.expectedSql());
        }

        List<String[]> table = new ArrayList<>();
        String[] header = new String[1 + 2 * v.columnHeaders().size() + 1];
        header[0] = "#";
        for (int c = 0; c < v.columnHeaders().size(); c++) {
            header[1 + 2 * c] = v.columnHeaders().get(c) + "<br>(expected)";
            header[2 + 2 * c] = v.columnHeaders().get(c) + "<br>(grid)";
        }
        header[header.length - 1] = "Result";
        table.add(header);
        java.util.Set<Integer> highlight = new java.util.HashSet<>();
        int shownMatching = 0;
        for (int r = 0; r < rows; r++) {
            boolean bad = badRows.contains(r);
            if (!bad && shownMatching >= MAX_MATCHING_ROWS_SHOWN) continue;
            if (!bad) shownMatching++;
            String[] line = new String[header.length];
            line[0] = String.valueOf(r + 1);
            for (int c = 0; c < v.columnHeaders().size(); c++) {
                line[1 + 2 * c] = r < v.expectedRows().size() ? v.expectedRows().get(r).get(c) : "—";
                line[2 + 2 * c] = r < v.actualRows().size() ? v.actualRows().get(r).get(c) : "—";
            }
            line[line.length - 1] = bad ? "MISMATCH" : "OK";
            if (bad) highlight.add(table.size());
            table.add(line);
        }
        if (table.size() > 1) {
            ReportLogger.infoLabeledTable("Row comparison — " + v.title()
                    + (rows > table.size() - 1 ? " (showing " + (table.size() - 1) + " of " + rows + " rows; all mismatches included)" : ""),
                    table.toArray(new String[0][]), highlight);
        }

        StepSummaryBuffer.record(v.title() + ": expected " + v.expectedTotal() + " row(s), grid " + v.actualTotal()
                + "; " + rows + " row(s) compared, " + mismatches.size() + " mismatch(es)", ok);
        if (ok) {
            ReportLogger.pass(v.title() + ": grid equals expected data (" + v.expectedTotal() + " total, " + rows + " row(s) compared)");
        } else {
            ReportLogger.fail(v.title() + ": " + mismatches.size() + " mismatch(es) — first: " + mismatches.get(0));
        }
        return mismatches;
    }
}
