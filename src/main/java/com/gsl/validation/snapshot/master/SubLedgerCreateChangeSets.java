package com.gsl.validation.snapshot.master;

import com.gsl.testdata.dto.SubLedgerData;
import com.gsl.validation.snapshot.ColumnRule;
import com.gsl.validation.snapshot.DocumentContext;
import com.gsl.validation.snapshot.ExpectedChangeSet;

/**
 * {@link ExpectedChangeSet} builder for Sub-Ledger Create flow — bringing master creation
 * to full voucher-parity snapshot diff coverage and {@code aud2_finsl} audit trail validation.
 * Parallels {@link com.gsl.validation.snapshot.finance.GeneralVoucherCreateChangeSets}.
 */
public final class SubLedgerCreateChangeSets {

    private SubLedgerCreateChangeSets() {}

    /**
     * Builds the Create-mode {@link ExpectedChangeSet} for Sub-Ledger entities.
     *
     * @param context resolved document context (carrying slcode, slid, audit state)
     * @param data    test data used to create this entity
     */
    public static ExpectedChangeSet build(DocumentContext context, SubLedgerData data) {
        ExpectedChangeSet.Builder builder = ExpectedChangeSet.builder("SubLedgerCreateChangeSets.build");

        // finsl — exactly one row per entity; BEFORE is empty, so any row appearing here is an INSERT.
        builder.expectRowInsert("finsl", row -> true);

        // User-supplied fields: MUST_CHANGE (classified as USER_CHANGE)
        if (data.getSubLedgerId() != null && !data.getSubLedgerId().isBlank()) {
            builder.rule("finsl", ColumnRule.mustChange("slid"));
        }
        if (data.getSubLedgerName() != null && !data.getSubLedgerName().isBlank()) {
            builder.rule("finsl", ColumnRule.mustChange("slname"));
        }
        if (data.getAlias() != null && !data.getAlias().isBlank()) {
            builder.rule("finsl", ColumnRule.mustChange("abbre"));
        }
        if (data.getPanNo() != null && !data.getPanNo().isBlank()) {
            builder.rule("finsl", ColumnRule.mustChange("pan"));
        }

        // Domain & system mandatory fields
        if (data.getDomain() != null) {
            builder.rule("finsl", ColumnRule.mustChangeTo("clstype", data.getDomain().getClsType()));
        }
        builder.rule("finsl", ColumnRule.mustChangeTo("ext", "N"));

        return builder.build();
    }
}
