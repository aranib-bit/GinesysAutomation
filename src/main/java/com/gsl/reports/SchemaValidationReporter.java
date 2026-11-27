package com.gsl.reports;

import com.gsl.api.validator.schema.SchemaCallResult;
import com.gsl.api.validator.schema.SchemaCheck;
import com.gsl.api.validator.schema.SchemaValidationLog;
import com.gsl.validation.ApiValidationLevel;
import com.gsl.validation.ValidationSwitches;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Renders the "Schema Validation" section: a context table (level, what the test was, totals), a one-row-per-call summary, then - per call
 * side - a table of every rule that was verified (path, kind of check, expected, actual, severity, status) so a reader can see what was
 * checked for structure, data types, required fields, value sets, array shape and conditional rules, not only what failed.
 *
 * <p>{@code report.validation.api.enabled=no} narrows each detail table to the failed/warning rows.
 */
public final class SchemaValidationReporter {

    private SchemaValidationReporter() {}

    /** @param context extra Field/Value rows describing the scenario (e.g. On Account, TDS provided), shown first */
    public static void render(Map<String, String> context) {
        List<SchemaCallResult> results = SchemaValidationLog.results();
        if (results.isEmpty() || !ExtentManager.hasTest()) return;
        boolean full = ValidationSwitches.mode(ValidationSwitches.Area.API) == ValidationSwitches.Mode.FULL;
        ApiValidationLevel level = SchemaValidationLog.level();

        long covered = results.stream().filter(SchemaCallResult::covered).count();
        long rules = 0, pass = 0, warn = 0, fail = 0, expected = 0;
        for (SchemaCallResult r : results) {
            rules += r.checks().size();
            pass += r.count(SchemaCheck.Status.PASS);
            warn += r.count(SchemaCheck.Status.WARN);
            fail += r.count(SchemaCheck.Status.FAIL);
            expected += r.count(SchemaCheck.Status.EXPECTED);
        }

        List<String[]> ctx = new ArrayList<>();
        ctx.add(new String[]{"Field", "Value"});
        ctx.add(new String[]{"Validation level (validation.api.level)", esc(level + " - " + describe(level))});
        if (context != null) context.forEach((k, v) -> ctx.add(new String[]{esc(k), esc(v)}));
        ctx.add(new String[]{"Call sides validated", results.size() + " (" + covered + " with a schema, " + (results.size() - covered) + " without)"});
        ctx.add(new String[]{"Rules checked", rules + " - passed " + pass + ", warnings " + warn + ", failed " + fail
                + (expected > 0 ? ", expected differences (spoiled request) " + expected : "")});
        ReportLogger.infoLabeledTable("Schema validation - what was verified and how strictly", ctx.toArray(new String[0][]));

        List<String[]> summary = new ArrayList<>();
        summary.add(new String[]{"Call", "Side", "Schema", "Rules", "Passed", "Expected", "Warnings", "Failed", "Result"});
        for (SchemaCallResult r : results) {
            if (!r.covered()) {
                summary.add(new String[]{esc(r.call()), r.side(), "none", "-", "-", "-", "-", "-", "NOT COVERED"});
                continue;
            }
            long f = r.count(SchemaCheck.Status.FAIL), w = r.count(SchemaCheck.Status.WARN), x = r.count(SchemaCheck.Status.EXPECTED);
            summary.add(new String[]{esc(r.call()), r.side(), esc(r.schemaFile()), String.valueOf(r.checks().size()),
                    String.valueOf(r.count(SchemaCheck.Status.PASS)), String.valueOf(x), String.valueOf(w), String.valueOf(f),
                    f > 0 ? "FAIL" : w > 0 ? "WARN" : x > 0 ? "EXPECTED (spoiled)" : "PASS"});
        }
        ReportLogger.infoLabeledTable("Schema validation - per call", summary.toArray(new String[0][]));

        for (SchemaCallResult r : results) {
            if (!r.covered() || r.checks().isEmpty()) continue;
            long f = r.count(SchemaCheck.Status.FAIL), w = r.count(SchemaCheck.Status.WARN);
            List<String[]> rows = new ArrayList<>();
            rows.add(new String[]{"Path", "Check", "Expected", "Actual", "Severity", "Status"});
            for (SchemaCheck c : r.checks()) {
                if (!full && !c.failedAny()) continue;
                rows.add(new String[]{esc(c.path()), esc(c.checkType()), esc(c.expected()), esc(c.actual()), c.severity().name(), c.status().name()});
            }
            if (rows.size() == 1) rows.add(new String[]{"(all " + r.checks().size() + " rules passed - detail hidden by report.validation.api.enabled=no)", "", "", "", "", "PASS"});
            long x = r.count(SchemaCheck.Status.EXPECTED);
            String title = r.call() + " " + r.side().toLowerCase() + " - " + r.checks().size() + " rules, " + f + " failed, " + w + " warning(s)"
                    + (x > 0 ? ", " + x + " expected difference(s) - " + r.note() : "") + "  [" + r.schemaFile() + "]";
            ReportLogger.infoHtml(FoldableSectionRenderer.foldableTable(FoldableSectionRenderer.ICO_API, esc(title), f + w + x > 0, rows.toArray(new String[0][]),
                    new String[]{"26%", "11%", "30%", "21%", "6%", "6%"}));
        }
    }

    private static String describe(ApiValidationLevel level) {
        return switch (level) {
            case BLOCKING -> "every failed check fails the test";
            case STAGED -> "failed core checks fail the test; failed detail checks (observed value sets) are warnings";
            case REPORT_ONLY -> "nothing fails the test; failed checks are warnings";
        };
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
