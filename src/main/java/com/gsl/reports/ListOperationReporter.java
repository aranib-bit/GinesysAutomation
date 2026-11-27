package com.gsl.reports;

import com.gsl.pages.pagecomponent.Finance.Operations.Common.columnfilter.OperationResult;

/**
 * Renders one list column operation ({@code ListColumnOperations.apply}) into the Extent report: what was asked, the
 * outcome with its typed reason, and the steps taken. A failed operation also adds a warning line, so a cascade that
 * falls back to another approach (e.g. exact-match search, then partial) still shows why the first one did not work.
 */
public final class ListOperationReporter {

    private ListOperationReporter() {
    }

    public static void report(OperationResult r) {
        ReportLogger.infoLabeledTable("Column operation — " + r.operation() + " on [" + r.column() + "]", new String[][]{
                {"Field", "Value"},
                {"Column", r.column()},
                {"Operation", r.operation()},
                {"Result", r.success() ? "SUCCESS" : "FAILED (" + r.reason() + ")"},
                {"Message", r.success() ? "" : r.message()},
                {"Steps", String.join("  >  ", r.trail())}});
        if (!r.success()) {
            ExtentLogger.warning("List column operation did not complete — " + r.describe());
        }
    }
}
