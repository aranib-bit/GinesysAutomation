package com.gsl.utils.dataprovider.fixture.finance;

import java.util.Set;

/**
 * The AP Voucher Create rows that stay in a {@code -Dexec.speed=FAST} run: one row per flow, all taken from rows that
 * already run in the MANDATORY group today. A FAST run keeps only these UI rows (plus the API tests); a SLOW run, or a
 * run with no speed set, keeps every row exactly as before.
 *
 * <p>Rows are identified by their placeholder test-case id (the {@code DB_...} ids assigned in
 * {@code DbApVoucherDataSource}), so the set is a plain, reviewable list and no existing scenario or row is renamed or
 * changed. Edit/Delete/Revert are single-row methods and are not filtered here; the slow-only Edit methods are marked
 * with {@code speeds = SLOW} on their {@code @FrameworkAnnotation}.
 */
public final class ApVoucherFastSet {

    /** Explicit ids: advance without TDS, advance with TDS (gross = TDS), FIFO, Reference-wise FIFO, and the one mismatch popup row. */
    private static final Set<String> IDS = Set.of(
            "DB_ADV_NO_TDS_MAND",
            "DB_ADV_TDS_MAND",
            "DB_AP_FIFO_BANK_SYSTEM",
            "DB_AP_REF_FIFO_BANK_SYSTEM",
            "DB_DOC_PARTIAL_UPDATE_PAYMENT_SELECT_DOC");

    /**
     * Select Document mandatory baseline rows are {@code DB_AP_SD_MAND_<CLASS>_<SYSTEM|USER>}. Only the SYSTEM-class
     * baseline runs in MANDATORY (the USER-class one is REGRESSION_PHASE1), and the bank-random variant shares the prefix
     * but is not a baseline, so both are excluded here.
     */
    private static final String SELECT_DOC_BASELINE_PREFIX = "DB_AP_SD_MAND_";
    private static final String SELECT_DOC_BASELINE_SYSTEM_SUFFIX = "_SYSTEM";
    private static final String SELECT_DOC_BANK_RANDOM_PREFIX = "DB_AP_SD_MAND_BANK_RANDOM_";

    private ApVoucherFastSet() {}

    /**
     * Whether the FAST row filter applies to {@code testMethodName}. It selects UI rows, so it must not filter an API test's rows
     * (they are the point of a FAST run). By convention an API-mode method name ends with {@code ViaApi}.
     */
    public static boolean appliesToMethod(String testMethodName) {
        return testMethodName == null || !testMethodName.endsWith("ViaApi");
    }

    /** True when the placeholder with this test-case id belongs in a FAST run. A null id is never fast. */
    public static boolean isFast(String testCaseId) {
        if (testCaseId == null) {
            return false;
        }
        if (IDS.contains(testCaseId)) {
            return true;
        }
        return testCaseId.startsWith(SELECT_DOC_BASELINE_PREFIX)
                && testCaseId.endsWith(SELECT_DOC_BASELINE_SYSTEM_SUFFIX)
                && !testCaseId.startsWith(SELECT_DOC_BANK_RANDOM_PREFIX);
    }
}
