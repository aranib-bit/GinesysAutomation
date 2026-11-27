package com.gsl.rules.edit.finance;

import com.gsl.enums.Finance.Operations.Common.DocumentMessageBoxMessage;
import com.gsl.enums.VoucherDomain;
import com.gsl.rules.edit.EditAction;
import com.gsl.rules.edit.EditRule;
import com.gsl.rules.edit.EditRuleSet;
import com.gsl.rules.edit.PageProfile;
import com.gsl.rules.edit.RuleLayer;
import com.gsl.rules.edit.SqlCriteria;
import com.gsl.rules.edit.Verdict;
import com.gsl.utils.dataprovider.fixture.finance.NegativeValidation;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

/**
 * The single catalogue of "what is allowed when editing a Finance voucher", layered GLOBAL &lt; MODULE (Finance) &lt; FAMILY (Voucher) &lt; PAGE
 * (AP / AR / GV). Business rules (docs/modules/finance/EDIT_RULES.md): Cash never accepts a future date; Bank accepts one inside the same
 * accounting year (a profile may later forbid it); a date cannot cross the accounting year; a voucher's date cannot move before its
 * cheque / NEFT / RTGS instrument date; a bank-integrated voucher's date is locked; BRS-done vouchers cannot be reverted; AP's date is
 * disabled on edit. Data sources, date selection and expected outcomes all read THIS set instead of carrying their own copies.
 */
public final class VoucherEditRules {

    /** Family shared by AP, AR and GV (and the other voucher pages). */
    public static final String FAMILY_VOUCHER = "Voucher";
    public static final String MODULE_FINANCE = "Finance";

    /** SQL form of the BRS rule - the alias {@code m} is the finvchmain header, as in every claim query. */
    public static final String BRS_NOT_DONE_SQL =
            "NOT EXISTS (SELECT 1 FROM finvchdet d2 WHERE d2.vchcode = m.vchcode AND d2.brsdt IS NOT NULL)";

    private VoucherEditRules() {}

    /** The page registry: which module and families each voucher page belongs to. */
    public static PageProfile profileOf(VoucherDomain domain) {
        return PageProfile.of(domain.name() + " Voucher", MODULE_FINANCE, FAMILY_VOUCHER);
    }

    /** The effective rules for one voucher page. */
    public static EditRuleSet<VoucherEditFacts, EditProposal> forPage(VoucherDomain domain) {
        PageProfile profile = profileOf(domain);
        List<EditRule<VoucherEditFacts, EditProposal>> rules = new ArrayList<>(globalRules());
        rules.addAll(financeRules());
        if (profile.inFamily(FAMILY_VOUCHER)) rules.addAll(voucherFamilyRules());
        rules.addAll(pageRules(domain));
        return EditRuleSet.compose(rules);
    }

    // ------------------------------------------------------------------ GLOBAL

    private static List<EditRule<VoucherEditFacts, EditProposal>> globalRules() {
        return List.of(
                FinanceRule.of("PERIOD_OPEN", RuleLayer.GLOBAL, EnumSet.of(EditAction.CLAIM_FOR_EDIT),
                        (r, f, p) -> f.isPeriodOpen() ? Verdict.allowed(r)
                                : Verdict.rejected(r, "PERIOD_CLOSED",
                                "The voucher's accounting year or finance month is closed - it cannot be edited.")),

                FinanceRule.of("DATE_IN_VOUCHER_ACCOUNTING_YEAR", RuleLayer.GLOBAL, EnumSet.of(EditAction.CHANGE_DATE),
                        (r, f, p) -> {
                            if (p == null || p.newDate() == null || f.getYearFirstDay() == null || f.getYearLastDay() == null) {
                                return Verdict.notApplicable(r);
                            }
                            boolean inside = !p.newDate().isBefore(f.getYearFirstDay()) && !p.newDate().isAfter(f.getYearLastDay());
                            return inside ? Verdict.allowed(r)
                                    : Verdict.rejected(r, NegativeValidation.GV_EDIT_DATE_CROSSES_ACCOUNTING_YEAR.name(),
                                    NegativeValidation.GV_EDIT_DATE_CROSSES_ACCOUNTING_YEAR.expectedMessage());
                        }));
    }

    private static boolean outsideYear(VoucherEditFacts f, java.time.LocalDate date) {
        return f.getYearFirstDay() != null && f.getYearLastDay() != null
                && (date.isBefore(f.getYearFirstDay()) || date.isAfter(f.getYearLastDay()));
    }

    // ------------------------------------------------------------------ MODULE: Finance

    private static List<EditRule<VoucherEditFacts, EditProposal>> financeRules() {
        return List.of(
                FinanceRule.of("BRS_DONE_BLOCKS_REVERT_AND_DATE", RuleLayer.MODULE,
                                EnumSet.of(EditAction.CLAIM_FOR_EDIT, EditAction.REVERT, EditAction.CHANGE_DATE),
                                (r, f, p) -> f.isBrsDone()
                                        ? Verdict.rejected(r, DocumentMessageBoxMessage.REVERT_BRS_ALREADY_DONE.name(),
                                        DocumentMessageBoxMessage.REVERT_BRS_ALREADY_DONE.getText())
                                        : Verdict.allowed(r))
                        .withCriteria((r, a) -> a == EditAction.CLAIM_FOR_EDIT
                                ? Optional.of(SqlCriteria.of(BRS_NOT_DONE_SQL)) : Optional.empty()),

                FinanceRule.of("CASH_NO_FUTURE_DATE", RuleLayer.MODULE, EnumSet.of(EditAction.CHANGE_DATE),
                        (r, f, p) -> {
                            if (!f.isCash() || p == null || p.newDate() == null || f.getToday() == null) return Verdict.notApplicable(r);
                            // A date outside the accounting year is already rejected by the year rule; the post-dating check is about in-year dates.
                            if (outsideYear(f, p.newDate())) return Verdict.notApplicable(r);
                            return p.newDate().isAfter(f.getToday())
                                    ? Verdict.rejected(r, NegativeValidation.GV_CASH_POST_DATED_NOT_ALLOWED.name(),
                                    NegativeValidation.GV_CASH_POST_DATED_NOT_ALLOWED.expectedMessage())
                                    : Verdict.allowed(r);
                        }),

                FinanceRule.of("BANK_FUTURE_DATE_WITHIN_YEAR", RuleLayer.MODULE, EnumSet.of(EditAction.CHANGE_DATE),
                        (r, f, p) -> {
                            if (f.isCash() || p == null || p.newDate() == null || f.getToday() == null
                                    || !p.newDate().isAfter(f.getToday()) || outsideYear(f, p.newDate())) {
                                return Verdict.notApplicable(r);
                            }
                            // Profile permission to post-date is not modelled yet (pdcAllowed == null): unrestricted, as the app behaves today.
                            return Boolean.FALSE.equals(f.getPdcAllowed())
                                    ? Verdict.rejected(r, "PDC_NOT_ALLOWED_BY_PROFILE", "The user's profile does not allow post-dated entries.")
                                    : Verdict.allowed(r);
                        }),

                FinanceRule.of("INSTRUMENT_DATE_NOT_AFTER_VOUCHER_DATE", RuleLayer.MODULE, EnumSet.of(EditAction.CHANGE_DATE),
                        (r, f, p) -> {
                            if (f.getInstrumentDate() == null || p == null || p.newDate() == null) return Verdict.notApplicable(r);
                            return p.newDate().isBefore(f.getInstrumentDate())
                                    ? Verdict.rejected(r, "INSTRUMENT_DATE_AFTER_VOUCHER_DATE",
                                    "Instrument date cannot be greater than voucher date.")
                                    : Verdict.allowed(r);
                        }),

                FinanceRule.of("BANK_INTEGRATED_DATE_LOCKED", RuleLayer.MODULE, EnumSet.of(EditAction.CHANGE_DATE),
                        (r, f, p) -> f.isBankIntegrated()
                                ? Verdict.locked(r, "BANK_INTEGRATED", "The voucher's Cash/Bank ledger has bank integration active - the date cannot be changed.")
                                : Verdict.notApplicable(r)));
    }

    // ------------------------------------------------------------------ FAMILY: Voucher

    private static List<EditRule<VoucherEditFacts, EditProposal>> voucherFamilyRules() {
        return List.of(
                FinanceRule.of("DATE_EDITABLE_ON_EDIT", RuleLayer.FAMILY, EnumSet.of(EditAction.CHANGE_DATE),
                        (r, f, p) -> Verdict.allowed(r)),

                FinanceRule.of("VOUCHER_NO_READONLY_ON_EDIT", RuleLayer.FAMILY, EnumSet.of(EditAction.CHANGE_VOUCHER_NO),
                        (r, f, p) -> Verdict.locked(r, "VOUCHER_NO_READONLY",
                                "The voucher number is read-only once the voucher exists.")));
    }

    // ------------------------------------------------------------------ PAGE

    private static List<EditRule<VoucherEditFacts, EditProposal>> pageRules(VoucherDomain domain) {
        if (domain == VoucherDomain.AP) {
            return List.of(
                    FinanceRule.of("DATE_EDITABLE_ON_EDIT", RuleLayer.PAGE, EnumSet.of(EditAction.CHANGE_DATE),
                                    (r, f, p) -> Verdict.locked(r, "AP_DATE_DISABLED_ON_EDIT",
                                            "AP Voucher's Date field is disabled when the voucher is opened for edit."))
                            .overriding("AP Voucher date is disabled on edit (business rule, FIN-AP-EDIT-DATE-DISABLED); "
                                    + "the voucher family allows it"));
        }
        return List.of();
    }
}
