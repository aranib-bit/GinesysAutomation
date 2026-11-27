package com.gsl.validation.snapshot.finance;

import com.gsl.validation.snapshot.DocumentContext;
import com.gsl.validation.snapshot.ExpectedChangeSet;
import com.gsl.validation.snapshot.VoucherSnapshot;

import com.gsl.validation.snapshot.ColumnRule;
import com.gsl.validation.snapshot.DbValueNormalizer;
import com.gsl.validation.snapshot.TableSnapshot;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.time.LocalDate;

/**
 * Named {@link ExpectedChangeSet} builders for a future AP Voucher Edit flow — plan §2, built now
 * per explicit user decision (DB-validation wiring only — see the plan's boxed scope reminder).
 * Thin AP-labeled layer over the common {@link VoucherEditChangeSets} rules, structurally
 * identical to {@link GeneralVoucherEditChangeSets}/{@link ARVoucherEditChangeSets} — AP uses the
 * same {@code finvchdet} columns for a basic amount/reversal edit.
 *
 * <p><b>Not yet called by any test</b> — there is no {@code EditApVoucher} test class, data
 * source, or Excel sheet in this pass. See {@link ARVoucherEditChangeSets}'s class Javadoc for
 * why this takes plain primitives rather than a typed DTO, and the same open item on AP's
 * sub-ledger/TDS columns not being modeled yet.
 */
public final class APVoucherEditChangeSets {

    private APVoucherEditChangeSets() {}

    /** Header-edit change set — see {@link VoucherEditChangeSets#headerEdit}. */
    public static ExpectedChangeSet headerEdit(DocumentContext context, VoucherSnapshot beforeSnapshot,
            String newRefno, String newRemarks, LocalDate newDate) {
        return VoucherEditChangeSets.headerEdit("APVoucherEditChangeSets.headerEdit", context, beforeSnapshot,
                newRefno, newRemarks, newDate);
    }

    /** Detail-line-edit change set — see {@link VoucherEditChangeSets#detailLineEdit}. {@code
     *  slcode} disambiguates two sub-ledger-applicable lines sharing the same {@code glcode} —
     *  pass {@code 0} for a line with no sub-ledger. {@code newLineNarration} is the edited
     *  line's own narration (e.g. {@code SubLedgerInformation.ledgerNarration}) — pass
     *  {@code null} when not editing/asserting a per-line narration. */
    public static ExpectedChangeSet detailLineEdit(DocumentContext context, VoucherSnapshot beforeSnapshot,
            String newRefno, String newRemarks, LocalDate newDate,
            long glcode, long slcode, boolean isDebit, BigDecimal newAmount, boolean newIsReversalYes,
            String newLineNarration) {
        return VoucherEditChangeSets.detailLineEdit("APVoucherEditChangeSets.detailLineEdit", context, beforeSnapshot,
                newRefno, newRemarks, newDate, glcode, slcode, isDebit, newAmount, newIsReversalYes, newLineNarration);
    }

    /**
     * Header-edit change set for a voucher whose captured tags were removed (API untag) BEFORE the
     * BEFORE snapshot and re-applied in the UI before Save ("Apply/Restore Sub-Ledger Adjustment").
     * The baseline therefore holds {@code adjamt=0} on the payment sub-ledger line and the restore
     * legitimately moves it to {@code before + restoredAdjustmentTotal}; every other row keeps the
     * strict MUST_NOT_CHANGE default. A null/zero total behaves exactly like
     * {@link #headerEdit(DocumentContext, VoucherSnapshot, String, String, LocalDate)}.
     *
     * <p>The adjusted line is the single sub-ledger ({@code slcode != 0}) {@code finvchdet} row in
     * the BEFORE snapshot; more than one candidate cannot be attributed, so that fails loudly
     * rather than guessing or loosening the rule.
     */
    public static ExpectedChangeSet headerEdit(DocumentContext context, VoucherSnapshot beforeSnapshot,
            String newRefno, String newRemarks, LocalDate newDate, BigDecimal restoredAdjustmentTotal) {
        ExpectedChangeSet base = headerEdit(context, beforeSnapshot, newRefno, newRemarks, newDate);
        if (restoredAdjustmentTotal == null || restoredAdjustmentTotal.signum() == 0) {
            return base;
        }
        ExpectedChangeSet.Builder builder = ExpectedChangeSet.builder("APVoucherEditChangeSets.headerEdit+restoredAdjustment")
                .mergeFrom(base);
        String rowKey = adjustedLineKey(beforeSnapshot);
        BigDecimal beforeAdj = beforeAdjamt(beforeSnapshot);
        BigDecimal expected = beforeAdj.add(restoredAdjustmentTotal);
        builder.rule("finvchdet", rowKey, ColumnRule.mustChangeTo("adjamt", expected));
        builder.rule("finpost", rowKey, ColumnRule.mustChangeTo("adjamt", expected));
        return builder.build();
    }

    /** Package-private for unit tests: {@code "glcode=G, slcode=S"} of the single sub-ledger line. */
    static String adjustedLineKey(VoucherSnapshot beforeSnapshot) {
        List<Map<String, Object>> candidates = subLedgerLines(beforeSnapshot);
        if (candidates.size() != 1) {
            throw new IllegalStateException("[AP Edit change set] cannot attribute the restored adjustment: expected exactly one "
                    + "sub-ledger (slcode != 0) finvchdet row in the BEFORE snapshot but found " + candidates.size());
        }
        Map<String, Object> row = candidates.get(0);
        return "glcode=" + DbValueNormalizer.displayString(DbValueNormalizer.getIgnoreCase(row, "glcode"))
                + ", slcode=" + DbValueNormalizer.displayString(DbValueNormalizer.getIgnoreCase(row, "slcode"));
    }

    private static BigDecimal beforeAdjamt(VoucherSnapshot beforeSnapshot) {
        Object raw = DbValueNormalizer.getIgnoreCase(subLedgerLines(beforeSnapshot).get(0), "adjamt");
        return raw == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(raw));
    }

    private static List<Map<String, Object>> subLedgerLines(VoucherSnapshot beforeSnapshot) {
        List<Map<String, Object>> out = new ArrayList<>();
        TableSnapshot det = beforeSnapshot == null ? null : beforeSnapshot.getTable("finvchdet");
        if (det == null) return out;
        for (Map<String, Object> row : det.getRows()) {
            Object sl = DbValueNormalizer.getIgnoreCase(row, "slcode");
            if (sl != null && !"0".equals(String.valueOf(sl)) && !"0".equals(DbValueNormalizer.displayString(sl))) {
                out.add(row);
            }
        }
        return out;
    }
}
