package com.tests.API;

import com.gsl.api.integration.ApVoucherApiRequestMapper;
import com.gsl.api.integration.ApVoucherApiRequestMapper.Kind;
import com.gsl.api.integration.ApVoucherApiRequestMapper.TdsRule;
import com.gsl.api.model.apvoucher.ApVoucherAdjustmentDetail;
import com.gsl.api.model.apvoucher.TdsSectionLookupResult;
import com.gsl.api.model.common.CashBankLedgerLookupResult;
import com.gsl.api.model.common.ReferenceSiteLookupResult;
import com.gsl.api.model.common.SubLedgerLookupResult;
import com.gsl.api.model.documentadjustment.PendingDocument;
import com.gsl.enums.CashBankType;
import com.gsl.testdata.Finance.Operations.Vouchers.APVoucher.DocumentInformation;
import com.gsl.testdata.Finance.Operations.Vouchers.APVoucher.SelectDocument;
import com.gsl.testdata.Finance.Operations.Vouchers.APVoucher.SubLedgerInformation;
import com.gsl.testdata.Finance.Operations.Vouchers.APVoucher.TdsAndNetPayable;
import com.gsl.testdata.dto.MergedFinanceApVoucherData;
import com.gsl.utils.dataprovider.fixture.finance.ApVoucherFastSet;
import com.gsl.utils.dataprovider.fixture.finance.ApVoucherScenarioType;
import com.gsl.utils.dataprovider.source.finance.ApiVoucherSupport;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** The data object to API request mapping rules: names resolve against what the API offers, unsupported shapes skip with a reason. */
public class ApVoucherApiRequestMapperUnitTest {

    private static final ApiVoucherSupport.Owner OWNER = new ApiVoucherSupport.Owner(1, "Hena Embroidery", 1, 339466L, "2026-11-12T00:00:00");

    private static SubLedgerLookupResult sl(long code, String name, String slid, String tdsApp) {
        return SubLedgerLookupResult.builder().slCode(code).slName(name).slid(slid).classType("S").glCode(900 + code).tdsApp(tdsApp).build();
    }

    private static SubLedgerInformation row(String name, String id) {
        return new SubLedgerInformation("TC", "1", name, id, "GL", "Hena Embroidery", "", "No", "No", new BigDecimal("100.00"), null, null);
    }

    private static MergedFinanceApVoucherData data(ApVoucherScenarioType scenario, boolean onAccount, boolean tds, int rows) {
        List<SubLedgerInformation> list = new ArrayList<>();
        for (int i = 0; i < rows; i++) list.add(row("Vendor " + i, "V" + i));
        DocumentInformation doc = new DocumentInformation("TC", "Hena Embroidery", "APVoucher", "CENTRAL BANK OF INDIA", "rem", LocalDate.now(), "REF-1", "Yes");
        return MergedFinanceApVoucherData.builder().scenarioType(scenario).documentInformation(doc).subLedgerInformationList(list)
                .onAccount(onAccount).tdsProvided(tds).build();
    }

    private static MergedFinanceApVoucherData withTds(String gross, String applicable) {
        MergedFinanceApVoucherData d = data(ApVoucherScenarioType.ADVANCE_WITH_TDS, true, true, 1);
        d.setTdsAndNetPayableList(List.of(new TdsAndNetPayable("TC", "1", "TDS ON TECHNICAL SERVICE", new BigDecimal(gross), new BigDecimal(applicable), "No", "GROSS_EQUALS_TDS")));
        return d;
    }

    private static SelectDocument sd(String docNo, String amount) {
        return new SelectDocument("TC", "1", docNo, LocalDate.now(), "INV", "R", LocalDate.now(), "Hena Embroidery", new BigDecimal(amount));
    }

    private static PendingDocument pending(String docNo, String entCode, String pendingAmount) {
        PendingDocument p = new PendingDocument();
        p.setDocument_No(docNo);
        p.setEntCode(entCode);
        p.setEntype("INV");
        p.setPending(new BigDecimal(pendingAmount));
        return p;
    }

    // ─── Which shapes are built, which skip ─────────────────────────────────

    @Test
    public void eachSupportedShapeIsRecognised() {
        Assert.assertEquals(ApVoucherApiRequestMapper.requireSupported(data(ApVoucherScenarioType.ADVANCE_NO_TDS, true, false, 1)), Kind.ADVANCE_NO_TDS);
        Assert.assertEquals(ApVoucherApiRequestMapper.requireSupported(withTds("100.00", "100.00")), Kind.ADVANCE_TDS);
        MergedFinanceApVoucherData doc = data(ApVoucherScenarioType.DOC_SELECT_DOCUMENT, false, false, 1);
        doc.setSelectDocumentList(List.of(sd("D1", "100.00")));
        Assert.assertEquals(ApVoucherApiRequestMapper.requireSupported(doc), Kind.DOC_SELECT);
    }

    @Test
    public void unsupportedShapesSkipWithAReason() {
        MergedFinanceApVoucherData noDocs = data(ApVoucherScenarioType.DOC_SELECT_DOCUMENT, false, false, 1);
        noDocs.setSelectDocumentList(List.of());
        for (MergedFinanceApVoucherData d : List.of(
                data(ApVoucherScenarioType.ADVANCE_NO_TDS, true, true, 1),       // TDS data on a no-TDS scenario
                data(ApVoucherScenarioType.ADVANCE_NO_TDS, true, false, 2),      // two rows
                data(ApVoucherScenarioType.DOC_PARTIAL_UPDATE_PAYMENT_SELECT_DOC, false, false, 1),   // a mismatch scenario: the confirmation is UI-only
                data(ApVoucherScenarioType.NEG_BLANK_CASHBANK, true, false, 1),                       // handled by negative(), not map()
                data(null, true, false, 1),                                      // no scenario
                noDocs)) {
            SkipException e = Assert.expectThrows(SkipException.class, () -> ApVoucherApiRequestMapper.requireSupported(d));
            Assert.assertTrue(e.getMessage().startsWith("Skipped"), e.getMessage());
        }
    }

    @Test
    public void fifoAndReferenceSitewiseFifoAndThePositiveBoundariesAreRecognised() {
        Assert.assertEquals(ApVoucherApiRequestMapper.requireSupported(data(ApVoucherScenarioType.DOC_FIFO, false, false, 1)), Kind.DOC_FIFO);
        Assert.assertEquals(ApVoucherApiRequestMapper.requireSupported(data(ApVoucherScenarioType.DOC_REFERENCE_SITEWISE_FIFO, false, false, 1)), Kind.DOC_REF_FIFO);
        Assert.assertEquals(ApVoucherApiRequestMapper.requireSupported(data(ApVoucherScenarioType.BOUND_AMOUNT_MIN_VALID, true, false, 1)), Kind.ADVANCE_NO_TDS);
        Assert.assertEquals(ApVoucherApiRequestMapper.requireSupported(data(ApVoucherScenarioType.BLANK_REFERENCE_ALLOWED, true, false, 1)), Kind.ADVANCE_NO_TDS);
    }

    @Test
    public void onlyTheServerRefusalScenariosAreProbedAsRefusals() {
        for (ApVoucherScenarioType s : List.of(ApVoucherScenarioType.NEG_BLANK_CASHBANK, ApVoucherScenarioType.NEG_BLANK_SUBLEDGER,
                ApVoucherScenarioType.BOUND_AMOUNT_MIN_INVALID, ApVoucherScenarioType.DOC_AMOUNT_NOT_ADJUSTED_INVALID)) {
            Assert.assertTrue(ApVoucherApiRequestMapper.isRefusalScenario(s), s.name());
        }
        for (ApVoucherScenarioType s : List.of(ApVoucherScenarioType.BOUND_AMOUNT_MIN_VALID, ApVoucherScenarioType.BLANK_REFERENCE_ALLOWED,
                ApVoucherScenarioType.NEG_BLANK_CASHBANK_ADD_ROW, ApVoucherScenarioType.NEG_BLANK_SUBLEDGER_RECOVER,
                ApVoucherScenarioType.NEG_EXTINCT_VENDOR_NOT_OFFERED, ApVoucherScenarioType.DOC_AMOUNT_READ_ONLY, ApVoucherScenarioType.ADVANCE_NO_TDS)) {
            Assert.assertFalse(ApVoucherApiRequestMapper.isRefusalScenario(s), s.name());
        }
    }

    // ─── FIFO allocation ────────────────────────────────────────────────────

    private static PendingDocument doc(String docNo, String date, String entCode, String pending, String site, String drCr) {
        PendingDocument p = pending(docNo, entCode, pending);
        p.setDocument_Date(date);
        p.setRef_Admsite_Name(site);
        p.setDebit_Credit(drCr);
        return p;
    }

    @Test
    public void theAllocationTakesTheOldestDocumentFirstAndTheLastOneOnlyPartially() {
        List<PendingDocument> pending = List.of(
                doc("NEW", "2026-03-01T00:00:00", "3", "-300.00", "S1", "C"),
                doc("OLD", "2026-01-01T00:00:00", "1", "-100.00", "S1", "C"),
                doc("MID", "2026-02-01T00:00:00", "2", "-200.00", "S1", "C"));
        List<ApVoucherApiRequestMapper.AllocationLine> lines = ApVoucherApiRequestMapper.allocate(pending, new BigDecimal("250.00"), null);
        Assert.assertEquals(lines.size(), 2);
        Assert.assertEquals(lines.get(0).document().getDocument_No(), "OLD");
        Assert.assertEquals(lines.get(0).amount(), new BigDecimal("100.00"));
        Assert.assertEquals(lines.get(1).document().getDocument_No(), "MID");
        Assert.assertEquals(lines.get(1).amount(), new BigDecimal("150.00"));   // partial: 250 - 100
    }

    @Test
    public void sameDateDocumentsAreOrderedByDocumentNumberSoTheOrderIsStable() {
        List<PendingDocument> pending = List.of(doc("B2", "2026-01-01T00:00:00", "2", "-50.00", "S1", "C"), doc("B1", "2026-01-01T00:00:00", "1", "-50.00", "S1", "C"));
        Assert.assertEquals(ApVoucherApiRequestMapper.allocate(pending, new BigDecimal("50.00"), null).get(0).document().getDocument_No(), "B1");
    }

    @Test
    public void anAllocationThatCannotBeCoveredIsNullAndDebitSideAndZeroDocumentsAreIgnored() {
        List<PendingDocument> pending = List.of(
                doc("A", "2026-01-01T00:00:00", "1", "-100.00", "S1", "C"),
                doc("DEBIT", "2025-01-01T00:00:00", "2", "-900.00", "S1", "D"),     // not an AP bill
                doc("ZERO", "2025-01-01T00:00:00", "3", "0.00", "S1", "C"));
        Assert.assertNull(ApVoucherApiRequestMapper.allocate(pending, new BigDecimal("100.01"), null));
        Assert.assertEquals(ApVoucherApiRequestMapper.allocate(pending, new BigDecimal("100.00"), null).size(), 1);
        Assert.assertEquals(ApVoucherApiRequestMapper.eligibleTotal(pending, null), new BigDecimal("100.00"));
    }

    @Test
    public void referenceSitewiseAllocationOnlyDrawsOnTheChosenSite() {
        List<PendingDocument> pending = List.of(
                doc("OLD-OTHER", "2026-01-01T00:00:00", "1", "-500.00", "Other", "C"),
                doc("ON-SITE", "2026-02-01T00:00:00", "2", "-80.00", "Chosen", "C"));
        Assert.assertEquals(ApVoucherApiRequestMapper.eligibleTotal(pending, "chosen"), new BigDecimal("80.00"));
        List<ApVoucherApiRequestMapper.AllocationLine> lines = ApVoucherApiRequestMapper.allocate(pending, new BigDecimal("80.00"), "Chosen");
        Assert.assertEquals(lines.size(), 1);
        Assert.assertEquals(lines.get(0).document().getDocument_No(), "ON-SITE");
        Assert.assertNull(ApVoucherApiRequestMapper.allocate(pending, new BigDecimal("80.01"), "Chosen"));
    }

    @Test
    public void aPartialTdsBehaviourSkipsBecauseTheRequestAlwaysDeductsOnTheFullGross() {
        SkipException e = Assert.expectThrows(SkipException.class, () -> ApVoucherApiRequestMapper.requireSupported(withTds("100.00", "99.00")));
        Assert.assertTrue(e.getMessage().contains("partial-TDS"), e.getMessage());
    }

    @Test
    public void aDataObjectThatWasNeverLoadedSkips() {
        Assert.assertThrows(SkipException.class, () -> ApVoucherApiRequestMapper.requireSupported(MergedFinanceApVoucherData.builder().build()));
    }

    // ─── Sub-ledger and TDS rules ───────────────────────────────────────────

    @Test
    public void theSubLedgerIsFoundByNameThenBySlid() {
        List<SubLedgerLookupResult> offered = List.of(sl(1, "Alpha", "A1", "NO"), sl(2, "Beta", "B2", "NO"));
        Assert.assertEquals(ApVoucherApiRequestMapper.findSubLedger(offered, row("beta", "zzz"), OWNER).getSlCode(), 2L);
        Assert.assertEquals(ApVoucherApiRequestMapper.findSubLedger(offered, row("Gamma", "a1"), OWNER).getSlCode(), 1L);
    }

    @Test
    public void twoPartiesWithTheSameNameAreToldApartBySlidThenByTheTdsRule() {
        // live: "AARUCHI FASHIONS PRIVATE LIMITED" exists as slCode 206 (tdsApp NO, listed first) and slCode 193 (tdsApp YES)
        List<SubLedgerLookupResult> offered = List.of(sl(206, "Aaruchi", "X206", "NO"), sl(193, "Aaruchi", "217", "YES"));
        Assert.assertEquals(ApVoucherApiRequestMapper.findSubLedger(offered, row("Aaruchi", "217"), OWNER, TdsRule.REQUIRED).getSlCode(), 193L, "slid wins");
        Assert.assertEquals(ApVoucherApiRequestMapper.findSubLedger(offered, row("Aaruchi", "unknown"), OWNER, TdsRule.REQUIRED).getSlCode(), 193L, "TDS rule picks the fitting one");
        Assert.assertEquals(ApVoucherApiRequestMapper.findSubLedger(offered, row("Aaruchi", "unknown"), OWNER, TdsRule.FORBIDDEN).getSlCode(), 206L);
    }

    @Test
    public void aSubLedgerTheApiDoesNotOfferSkipsAndNamesIt() {
        SkipException e = Assert.expectThrows(SkipException.class, () ->
                ApVoucherApiRequestMapper.findSubLedger(List.of(sl(1, "Alpha", "A1", "NO")), row("Gamma", "G9"), OWNER));
        Assert.assertTrue(e.getMessage().contains("Gamma") && e.getMessage().contains("Hena Embroidery"), e.getMessage());
    }

    @Test
    public void theTdsFlagMustFitTheScenarioAndTheVendorIsNeverSwapped() {
        List<SubLedgerLookupResult> tdsVendor = List.of(sl(1, "Alpha", "A1", "YES"));
        List<SubLedgerLookupResult> plainVendor = List.of(sl(1, "Alpha", "A1", "NO"));
        Assert.assertTrue(Assert.expectThrows(SkipException.class, () ->
                ApVoucherApiRequestMapper.findSubLedger(tdsVendor, row("Alpha", "A1"), OWNER, TdsRule.FORBIDDEN)).getMessage().contains("TDS-applicable"));
        Assert.assertTrue(Assert.expectThrows(SkipException.class, () ->
                ApVoucherApiRequestMapper.findSubLedger(plainVendor, row("Alpha", "A1"), OWNER, TdsRule.REQUIRED)).getMessage().contains("not TDS-applicable"));
        Assert.assertNotNull(ApVoucherApiRequestMapper.findSubLedger(tdsVendor, row("Alpha", "A1"), OWNER, TdsRule.REQUIRED));
        Assert.assertNotNull(ApVoucherApiRequestMapper.findSubLedger(tdsVendor, row("Alpha", "A1"), OWNER, TdsRule.ANY));
        Assert.assertNotNull(ApVoucherApiRequestMapper.findSubLedger(plainVendor, row("Alpha", "A1"), OWNER, TdsRule.ANY));
    }

    @Test
    public void aNegativeScenarioAlwaysGetsAValidNonTdsSubLedgerSoOnlyOneThingIsWrongWithTheRequest() {
        List<SubLedgerLookupResult> offered = List.of(sl(1, "Tds Vendor", "T1", "YES"), sl(2, "Plain Vendor", "P2", "NO"));
        // The data object's own vendor is used when it is valid...
        Assert.assertEquals(ApVoucherApiRequestMapper.lenientSubLedger(offered, row("Plain Vendor", "P2"), OWNER).getSlCode(), 2L);
        // ...swapped when it is TDS-applicable (a TDS refusal would hide the defect under test), not offered, blank, or there is no row at all.
        Assert.assertEquals(ApVoucherApiRequestMapper.lenientSubLedger(offered, row("Tds Vendor", "T1"), OWNER).getSlCode(), 2L);
        Assert.assertEquals(ApVoucherApiRequestMapper.lenientSubLedger(offered, row("Unknown", "U9"), OWNER).getSlCode(), 2L);
        Assert.assertEquals(ApVoucherApiRequestMapper.lenientSubLedger(offered, row("", ""), OWNER).getSlCode(), 2L);
        Assert.assertEquals(ApVoucherApiRequestMapper.lenientSubLedger(offered, null, OWNER).getSlCode(), 2L);
        Assert.assertThrows(SkipException.class, () -> ApVoucherApiRequestMapper.lenientSubLedger(List.of(sl(1, "Tds Vendor", "T1", "YES")), null, OWNER));
    }

    @Test
    public void tdsIsRoundedToAWholeRupeeAndNetIsGrossMinusThat() {
        BigDecimal[] t = ApVoucherApiRequestMapper.tdsFor(100.0, 10.0);     // 10.00 -> 10
        Assert.assertEquals(t[0], new BigDecimal("10.00"));
        Assert.assertEquals(t[1], new BigDecimal("90.00"));
        BigDecimal[] r = ApVoucherApiRequestMapper.tdsFor(1234.0, 2.0);     // 24.68 -> 25
        Assert.assertEquals(r[0], new BigDecimal("25.00"));
        Assert.assertEquals(r[1], new BigDecimal("1209.00"));
    }

    @Test
    public void theTdsAmountIsSentAtTwoDecimalsBecauseTheServerRefusesAnyOtherFigure() {
        // Live refusal: "Supplied TDS amount '2.22222' does not match with calculated amount '2.22'" (gross 100 at a rate of 2.2222222%).
        TdsSectionLookupResult s = new TdsSectionLookupResult();
        s.setTdsName("TDS");
        s.setCode(3);
        s.setTdsRate(2.2222222);
        com.gsl.api.model.apvoucher.ApVoucherCreateRequest req = com.gsl.api.webapi.factory.ApVoucherRequestFactory.create(
                new com.gsl.api.webapi.factory.ApVoucherRequestFactory.Inputs(sl(1, "Alpha", "A1", "YES"), 1, 2, 3, 1, 1, 9L,
                        "2026-11-12T00:00:00", 100.0, s, 5L, null, List.of()), "r1");
        com.gsl.api.model.apvoucher.ApVoucherDetailLine line = req.getApVoucherDetail().get(0);
        Assert.assertEquals(line.getTdsAmt(), 2.22, 0.0000001);
        // Second live refusal: "Supplied TDS rounded amount '2.0' does not match with calculated rounded amount '3'": the whole-rupee deduction rounds UP.
        Assert.assertEquals(line.getTdsRoundOffAmt(), 3.0, 0.0000001);
        Assert.assertEquals(line.getNetPayable(), 97.0, 0.0000001);
        Assert.assertEquals(ApVoucherApiRequestMapper.tdsFor(100.0, 2.2222222)[0], new BigDecimal("3.00"));
        Assert.assertEquals(ApVoucherApiRequestMapper.tdsFor(100.0, 2.2222222)[1], new BigDecimal("97.00"));
        Assert.assertEquals(ApVoucherApiRequestMapper.tdsFor(100.0, 10.0)[1], new BigDecimal("90.00"));   // an exact figure is not bumped
    }

    @Test
    public void theTdsSectionIsPickedByNameElseSkipsListingWhatIsOffered() {
        TdsSectionLookupResult a = new TdsSectionLookupResult();
        a.setTdsName("TDS ON TECHNICAL SERVICE");
        a.setCode(3);
        TdsSectionLookupResult b = new TdsSectionLookupResult();
        b.setTdsName("TDS ON RENT");
        b.setCode(4);
        Assert.assertEquals(ApVoucherApiRequestMapper.pickTdsSection(List.of(a, b), "tds on rent", sl(1, "Alpha", "A1", "YES")).getCode(), 4L);
        SkipException e = Assert.expectThrows(SkipException.class, () ->
                ApVoucherApiRequestMapper.pickTdsSection(List.of(a, b), "TDS ON CONTRACT", sl(1, "Alpha", "A1", "YES")));
        Assert.assertTrue(e.getMessage().contains("TDS ON RENT") && e.getMessage().contains("TDS ON CONTRACT"), e.getMessage());
    }

    // ─── Document adjustments ───────────────────────────────────────────────

    @Test
    public void eachListedDocumentBecomesOneAdjustmentWithTheDataObjectsAmount() {
        List<ApVoucherAdjustmentDetail> out = ApVoucherApiRequestMapper.adjustmentsFor(
                List.of(sd("D2", "40.00"), sd("D1", "60.50")),
                List.of(pending("D1", "101", "-60.50"), pending("D2", "102", "40.00")), sl(1, "Alpha", "A1", "NO"));
        Assert.assertEquals(out.size(), 2);
        Assert.assertEquals(out.get(0).getDocCode(), 102L);
        Assert.assertEquals(out.get(0).getAdjustedAmount(), 40.0, 0.0001);
        Assert.assertEquals(out.get(0).getInvoiceAdjustedAmountAfterDiscount(), 40.0, 0.0001);
        Assert.assertEquals(out.get(1).getDocCode(), 101L);
        Assert.assertEquals(out.get(1).getActualAmount(), 60.50, 0.0001);   // actual = the absolute pending
        Assert.assertEquals(out.get(1).getDocumentType(), "INV");
    }

    @Test
    public void aDocumentThatIsNoLongerPendingSkipsAndNamesIt() {
        SkipException e = Assert.expectThrows(SkipException.class, () -> ApVoucherApiRequestMapper.adjustmentsFor(
                List.of(sd("GONE", "10.00")), List.of(pending("D1", "101", "10.00")), sl(1, "Alpha", "A1", "NO")));
        Assert.assertTrue(e.getMessage().contains("GONE") && e.getMessage().contains("Alpha"), e.getMessage());
    }

    // ─── Reference site and cash/bank ───────────────────────────────────────

    @Test
    public void theReferenceSiteIsTheNamedOneElseTheOwnerSiteElseTheFirst() {
        ReferenceSiteLookupResult owner = new ReferenceSiteLookupResult();
        owner.setCode(1);
        owner.setName("Hena Embroidery");
        ReferenceSiteLookupResult other = new ReferenceSiteLookupResult();
        other.setCode(7);
        other.setName("Branch");
        Assert.assertEquals(ApVoucherApiRequestMapper.pickReferenceSite(List.of(other, owner), "branch", 1).getCode(), 7L);
        Assert.assertEquals(ApVoucherApiRequestMapper.pickReferenceSite(List.of(other, owner), null, 1).getCode(), 1L);
        Assert.assertEquals(ApVoucherApiRequestMapper.pickReferenceSite(List.of(other), "unknown", 1).getCode(), 7L);
        Assert.assertNull(ApVoucherApiRequestMapper.pickReferenceSite(List.of(), null, 1));
    }

    @Test
    public void theNamedCashBankLedgerIsUsedWhenOfferedElseOneOfTheWantedKind() {
        CashBankLedgerLookupResult bankA = CashBankLedgerLookupResult.builder().glCode(10).glName("CENTRAL BANK OF INDIA").sourceType("B").build();
        CashBankLedgerLookupResult bankB = CashBankLedgerLookupResult.builder().glCode(11).glName("OTHER BANK").sourceType("B").build();
        CashBankLedgerLookupResult cash = CashBankLedgerLookupResult.builder().glCode(12).glName("CASH").sourceType("C").build();
        List<String> log = new ArrayList<>();
        Assert.assertEquals(ApVoucherApiRequestMapper.pickCashBank(List.of(cash, bankB, bankA), "central bank of india", CashBankType.BANK, OWNER, log).getGlCode(), 10L);
        log.clear();
        Assert.assertEquals(ApVoucherApiRequestMapper.pickCashBank(List.of(cash, bankB), "NOT OFFERED", CashBankType.BANK, OWNER, log).getGlCode(), 11L);
        Assert.assertTrue(log.stream().anyMatch(l -> l.contains("not offered")), String.valueOf(log));
    }

    @Test
    public void theFastRowFilterNeverAppliesToAnApiMethod() {
        Assert.assertFalse(ApVoucherFastSet.appliesToMethod("createApVoucherAdvanceNoTdsViaApi"));
        Assert.assertFalse(ApVoucherFastSet.appliesToMethod("createApVoucherAdvanceTdsViaApi"));
        Assert.assertFalse(ApVoucherFastSet.appliesToMethod("createApVoucherSelectDocumentViaApi"));
        Assert.assertTrue(ApVoucherFastSet.appliesToMethod("createApVoucherAdvancePayment"));
        Assert.assertTrue(ApVoucherFastSet.appliesToMethod("createApVoucherDocumentPayment"));
    }
}
