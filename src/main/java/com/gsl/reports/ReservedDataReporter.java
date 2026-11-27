package com.gsl.reports;

import com.gsl.database.DocumentReservationRegistry;
import com.gsl.database.ReferenceSiteAmountRegistry;
import com.gsl.database.reservation.DataClaims;

import java.util.ArrayList;
import java.util.List;

/**
 * The report's "Reserved data" table: everything the running test holds so it can never be used by another test running at the same time (pending
 * documents, vouchers and cheque leaves, reference-site amounts, doc-scheme slots). Makes a collision diagnosable from the report: the other test's table
 * would not list the same key. Does nothing when the test holds nothing.
 */
public final class ReservedDataReporter {

    private ReservedDataReporter() {}

    public static void render() {
        if (!ExtentManager.hasTest()) return;
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Resource", "Key", "Held by"});
        String thread = Thread.currentThread().getName();
        for (String k : DocumentReservationRegistry.heldByCurrentThread()) {
            rows.add(new String[]{k.startsWith("CHQ:") ? "Cheque leaf" : "Document / voucher", esc(k), thread});
        }
        for (String k : ReferenceSiteAmountRegistry.heldByCurrentThread()) {
            rows.add(new String[]{"Reference-site amount (sub-ledger | id | site)", esc(k), thread});
        }
        for (String k : DataClaims.heldByCurrentThread()) {
            rows.add(new String[]{k.startsWith("SCHEME/") ? "Doc-scheme slot" : "Claim", esc(k), thread});
        }
        if (rows.size() == 1) return;
        ReportLogger.infoLabeledTable("Reserved data - claimed by this test until it ends (shared across threads and runs)", rows.toArray(new String[0][]));
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
