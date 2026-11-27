package com.tests.rules;

import com.gsl.enums.CashBankType;
import com.gsl.enums.VoucherDomain;
import com.gsl.rules.edit.EditAction;
import com.gsl.rules.edit.EditRule;
import com.gsl.rules.edit.EditRuleSet;
import com.gsl.rules.edit.RuleLayer;
import com.gsl.rules.edit.SqlCriteria;
import com.gsl.rules.edit.Verdict;
import com.gsl.rules.edit.finance.EditProposal;
import com.gsl.rules.edit.finance.VoucherEditFacts;
import com.gsl.rules.edit.finance.VoucherEditFactsReader;
import com.gsl.rules.edit.finance.VoucherEditRules;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** The layered edit-rule engine and the Finance voucher rule catalogue (pure logic, no DB, no browser). */
public class EditRuleEngineUnitTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 27);
    private static final LocalDate YEAR_FIRST = LocalDate.of(2026, 4, 1);
    private static final LocalDate YEAR_LAST = LocalDate.of(2027, 3, 31);

    private static VoucherEditFacts.VoucherEditFactsBuilder facts(CashBankType type) {
        return VoucherEditFacts.builder().domain(VoucherDomain.GV).vchcode(1).releaseStatus("U").voucherDate(LocalDate.of(2026, 10, 10))
                .cashBank(type).periodOpen(true).yearFirstDay(YEAR_FIRST).yearLastDay(YEAR_LAST).today(TODAY);
    }

    private static Optional<Verdict> block(VoucherDomain page, VoucherEditFacts f, LocalDate newDate) {
        return VoucherEditRules.forPage(page).firstBlock(EditAction.CHANGE_DATE, f, EditProposal.date(newDate));
    }

    // ------------------------------------------------------------------ generic engine

    /** Minimal rule over String facts / Object proposal to test composition without the Finance types. */
    private record TestRule(String id, RuleLayer layer, String reason) implements EditRule<String, Object> {
        @Override public boolean appliesTo(EditAction action) { return true; }
        @Override public Verdict evaluate(String facts, Object proposal) { return Verdict.allowed(this); }
        @Override public Optional<String> overrideReason() { return Optional.ofNullable(reason); }
        @Override public Optional<SqlCriteria> claimCriteria(EditAction action) { return Optional.empty(); }
    }

    @Test
    public void moreSpecificLayerReplacesTheLessSpecificRuleOfTheSameId() {
        EditRuleSet<String, Object> set = EditRuleSet.compose(List.of(
                new TestRule("X", RuleLayer.FAMILY, null), new TestRule("X", RuleLayer.PAGE, "page differs")));
        Assert.assertEquals(set.rules().size(), 1);
        Assert.assertEquals(set.rules().get(0).layer(), RuleLayer.PAGE);
        Assert.assertEquals(set.overrides().size(), 1);
        Assert.assertTrue(set.overrides().get(0).contains("page differs"));
    }

    @Test(expectedExceptions = IllegalStateException.class, expectedExceptionsMessageRegExp = ".*without an override reason.*")
    public void aSilentOverrideIsRejected() {
        EditRuleSet.compose(List.of(new TestRule("X", RuleLayer.MODULE, null), new TestRule("X", RuleLayer.PAGE, null)));
    }

    @Test(expectedExceptions = IllegalStateException.class, expectedExceptionsMessageRegExp = ".*defined twice.*")
    public void theSameIdTwiceInOneLayerIsRejected() {
        EditRuleSet.compose(List.of(new TestRule("X", RuleLayer.FAMILY, null), new TestRule("X", RuleLayer.FAMILY, "again")));
    }

    // ------------------------------------------------------------------ date rules

    @Test
    public void cashNeverAcceptsAFutureDate() {
        Verdict v = block(VoucherDomain.GV, facts(CashBankType.CASH).build(), TODAY.plusDays(3)).orElseThrow();
        Assert.assertEquals(v.ruleId(), "CASH_NO_FUTURE_DATE");
        Assert.assertEquals(v.code(), "GV_CASH_POST_DATED_NOT_ALLOWED");
        Assert.assertEquals(v.outcome(), Verdict.Outcome.REJECTED);
    }

    @Test
    public void bankAcceptsAFutureDateInsideTheYear() {
        Assert.assertTrue(block(VoucherDomain.GV, facts(CashBankType.BANK).build(), TODAY.plusDays(30)).isEmpty());
    }

    @Test
    public void bankFutureDateIsRejectedWhenTheProfileForbidsPostDating() {
        Verdict v = block(VoucherDomain.GV, facts(CashBankType.BANK).pdcAllowed(false).build(), TODAY.plusDays(1)).orElseThrow();
        Assert.assertEquals(v.ruleId(), "BANK_FUTURE_DATE_WITHIN_YEAR");
        Assert.assertTrue(block(VoucherDomain.GV, facts(CashBankType.BANK).pdcAllowed(true).build(), TODAY.plusDays(1)).isEmpty());
    }

    @Test
    public void aDateOutsideTheAccountingYearIsRejectedForEveryLedgerType() {
        for (CashBankType type : CashBankType.values()) {
            Verdict v = block(VoucherDomain.GV, facts(type).build(), YEAR_LAST.plusDays(1)).orElseThrow();
            Assert.assertEquals(v.code(), "GV_EDIT_DATE_CROSSES_ACCOUNTING_YEAR");
            Assert.assertEquals(v.layer(), RuleLayer.GLOBAL);
        }
    }

    @Test
    public void theNewDateCannotPrecedeTheInstrumentDate() {
        VoucherEditFacts f = facts(CashBankType.BANK).instrumentDate(LocalDate.of(2026, 11, 20)).build();
        Verdict v = block(VoucherDomain.GV, f, LocalDate.of(2026, 11, 19)).orElseThrow();
        Assert.assertEquals(v.ruleId(), "INSTRUMENT_DATE_NOT_AFTER_VOUCHER_DATE");
        Assert.assertEquals(v.message(), "Instrument date cannot be greater than voucher date.");
        Assert.assertTrue(block(VoucherDomain.GV, f, LocalDate.of(2026, 11, 20)).isEmpty(), "the same day is allowed");
        Assert.assertTrue(block(VoucherDomain.GV, f, LocalDate.of(2026, 11, 21)).isEmpty());
    }

    @Test
    public void aBankIntegratedLedgerLocksTheDate() {
        Verdict v = block(VoucherDomain.GV, facts(CashBankType.BANK).bankIntegrated(true).build(), TODAY.minusDays(2)).orElseThrow();
        Assert.assertEquals(v.outcome(), Verdict.Outcome.LOCKED);
        Assert.assertEquals(v.ruleId(), "BANK_INTEGRATED_DATE_LOCKED");
    }

    @Test
    public void bankIntegrationIsActiveOnlyInsideItsActivationWindow() {
        LocalDate on = LocalDate.of(2026, 5, 1);
        LocalDate off = LocalDate.of(2026, 9, 1);
        Assert.assertFalse(VoucherEditFactsReader.bankIntegrated(null, null, null, TODAY), "no status = no integration");
        Assert.assertFalse(VoucherEditFactsReader.bankIntegrated("  ", on, null, TODAY));
        Assert.assertTrue(VoucherEditFactsReader.bankIntegrated("ACTIVE", on, null, TODAY), "open-ended");
        Assert.assertTrue(VoucherEditFactsReader.bankIntegrated("ACTIVE", on, off, LocalDate.of(2026, 7, 1)));
        Assert.assertFalse(VoucherEditFactsReader.bankIntegrated("ACTIVE", on, off, TODAY), "after deactivation");
        Assert.assertFalse(VoucherEditFactsReader.bankIntegrated("ACTIVE", on, null, LocalDate.of(2026, 4, 30)), "before activation");
    }

    // ------------------------------------------------------------------ layering across pages

    @Test
    public void theApPageLocksTheDateAndGvAndArDoNot() {
        VoucherEditFacts f = facts(CashBankType.BANK).build();
        LocalDate d = LocalDate.of(2026, 10, 15);
        Verdict ap = block(VoucherDomain.AP, f, d).orElseThrow();
        Assert.assertEquals(ap.outcome(), Verdict.Outcome.LOCKED);
        Assert.assertEquals(ap.layer(), RuleLayer.PAGE);
        Assert.assertEquals(ap.ruleId(), "DATE_EDITABLE_ON_EDIT");
        Assert.assertTrue(block(VoucherDomain.GV, f, d).isEmpty());
        Assert.assertTrue(block(VoucherDomain.AR, f, d).isEmpty());
        Assert.assertEquals(VoucherEditRules.forPage(VoucherDomain.AP).overrides().size(), 1, "the AP discrepancy is recorded");
        Assert.assertTrue(VoucherEditRules.forPage(VoucherDomain.GV).overrides().isEmpty());
    }

    @Test
    public void theVoucherNumberIsReadOnlyOnEveryVoucherPage() {
        for (VoucherDomain d : new VoucherDomain[]{VoucherDomain.AP, VoucherDomain.AR, VoucherDomain.GV}) {
            Verdict v = VoucherEditRules.forPage(d).firstBlock(EditAction.CHANGE_VOUCHER_NO, facts(CashBankType.BANK).build(),
                    EditProposal.none()).orElseThrow();
            Assert.assertEquals(v.outcome(), Verdict.Outcome.LOCKED);
        }
    }

    // ------------------------------------------------------------------ claim eligibility + SQL form

    @Test
    public void aBrsDoneVoucherAndAClosedPeriodAreNotClaimable() {
        EditRuleSet<VoucherEditFacts, EditProposal> rules = VoucherEditRules.forPage(VoucherDomain.AR);
        Assert.assertTrue(rules.firstBlock(EditAction.CLAIM_FOR_EDIT, facts(CashBankType.BANK).build(), EditProposal.none()).isEmpty());
        Verdict brs = rules.firstBlock(EditAction.CLAIM_FOR_EDIT, facts(CashBankType.BANK).brsDone(true).build(), EditProposal.none()).orElseThrow();
        Assert.assertEquals(brs.code(), "REVERT_BRS_ALREADY_DONE");
        Verdict closed = rules.firstBlock(EditAction.CLAIM_FOR_EDIT, facts(CashBankType.BANK).periodOpen(false).build(), EditProposal.none()).orElseThrow();
        Assert.assertEquals(closed.ruleId(), "PERIOD_OPEN");
    }

    @Test
    public void theBrsRuleHasASqlFormUsedByTheClaimQueries() {
        List<SqlCriteria> criteria = VoucherEditRules.forPage(VoucherDomain.GV).claimCriteria(EditAction.CLAIM_FOR_EDIT);
        Assert.assertEquals(criteria.size(), 1);
        Assert.assertEquals(criteria.get(0).fragment(), VoucherEditRules.BRS_NOT_DONE_SQL);
        Assert.assertTrue(criteria.get(0).fragment().contains("brsdt IS NOT NULL"));
        Assert.assertTrue(VoucherEditRules.forPage(VoucherDomain.GV).claimCriteria(EditAction.CHANGE_DATE).isEmpty());
    }

    // ------------------------------------------------------------------ parity with the expectations the GV variants used to hard-code

    @Test
    public void theEngineReproducesTheGvVariantExpectations() {
        // CROSS_YEAR_INVALID: lastValidDay + 1 -> rejected with the cross-year message
        Assert.assertEquals(block(VoucherDomain.GV, facts(CashBankType.BANK).build(), YEAR_LAST.plusDays(1)).orElseThrow().code(),
                "GV_EDIT_DATE_CROSSES_ACCOUNTING_YEAR");
        // FUTURE_DATE on a Cash ledger -> rejected with the post-dated-cash message
        Assert.assertEquals(block(VoucherDomain.GV, facts(CashBankType.CASH).build(), TODAY.plusDays(10)).orElseThrow().code(),
                "GV_CASH_POST_DATED_NOT_ALLOWED");
        // FUTURE_DATE on a Bank ledger -> accepted
        Assert.assertTrue(block(VoucherDomain.GV, facts(CashBankType.BANK).build(), TODAY.plusDays(10)).isEmpty());
        // RANDOM_MID / FIRST_DAY / LAST_DAY (past, same year) -> accepted
        for (LocalDate d : new LocalDate[]{YEAR_FIRST, LocalDate.of(2026, 9, 9), TODAY}) {
            Assert.assertTrue(block(VoucherDomain.GV, facts(CashBankType.CASH).build(), d).isEmpty(), d.toString());
        }
    }
}
