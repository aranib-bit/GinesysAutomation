package com.gsl.api.integration;

import com.gsl.api.client.ApVoucherApiClient;
import com.gsl.api.client.DocumentAdjustmentApiClient;
import com.gsl.api.core.ApiSessionBundle;
import com.gsl.api.model.apvoucher.ApVoucherAdjustmentDetail;
import com.gsl.api.model.apvoucher.ApVoucherCreateRequest;
import com.gsl.api.model.apvoucher.TdsSectionLookupResult;
import com.gsl.api.model.common.CashBankLedgerLookupResult;
import com.gsl.api.model.common.DocNumberSchemeEntry;
import com.gsl.api.model.common.ReferenceSiteLookupResult;
import com.gsl.api.model.common.SubLedgerLookupResult;
import com.gsl.api.model.documentadjustment.PendingDocument;
import com.gsl.api.webapi.factory.ApVoucherRequestFactory;
import com.gsl.enums.CashBankType;
import com.gsl.enums.VoucherDomain;
import com.gsl.testdata.Finance.Operations.Vouchers.APVoucher.DocumentInformation;
import com.gsl.testdata.Finance.Operations.Vouchers.APVoucher.SelectDocument;
import com.gsl.testdata.Finance.Operations.Vouchers.APVoucher.SubLedgerInformation;
import com.gsl.testdata.Finance.Operations.Vouchers.APVoucher.TdsAndNetPayable;
import com.gsl.testdata.dto.MergedFinanceApVoucherData;
import com.gsl.utils.dataprovider.fixture.finance.ApVoucherScenarioType;
import com.gsl.utils.dataprovider.source.finance.ApiVoucherSupport;
import org.testng.SkipException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Turns the test-data object the AP Voucher data source built ({@link MergedFinanceApVoucherData}, the same one the UI test fills
 * the form from) into an API create request, so one data object can be executed by either run mode. The data object carries
 * NAMES (owner site, doc scheme, cash/bank ledger, sub-ledger, TDS section, reference site, document numbers); the API needs CODES,
 * so each name is looked up in the API's own lists for the logged-in user.
 *
 * <p>Scenarios mapped today (one sub-ledger row each): an advance without TDS ({@link Kind#ADVANCE_NO_TDS}), an advance with TDS whose
 * applicable amount equals the gross ({@link Kind#ADVANCE_TDS}), and a document payment by Select Document ({@link Kind#DOC_SELECT}).
 * Anything else is a visible skip, not a guess; FIFO, reference-wise FIFO, partial-TDS and multi-row vouchers are added as they are built.
 *
 * <p>What the API accepts can differ from what the DB source picked at random (owner site, cash/bank ledger, doc scheme), so the
 * request is built from values the API offers and {@link Mapped} reports what was actually sent, for the caller to align the data
 * object to. Validation then checks that the database holds what was sent. The header "Reference" is not part of the API request, so the
 * aligned document leaves it blank and the validator skips that comparison.
 */
public final class ApVoucherApiRequestMapper {

    /** The shapes this mapper can build. */
    public enum Kind { ADVANCE_NO_TDS, ADVANCE_TDS, DOC_SELECT, DOC_FIFO, DOC_REF_FIFO }

    /** Whether the sub-ledger the request posts to must, must not, or may be TDS-applicable. */
    public enum TdsRule { REQUIRED, FORBIDDEN, ANY }

    /**
     * @param request         the create request to post
     * @param alignedDocument the header values that request really carries (owner site, doc scheme, cash/bank, remarks, date, no reference)
     * @param subLedger       the sub-ledger the line posts to
     * @param referenceSite   the reference-site name sent on the line (for the data object's row)
     * @param owner           the owner site / OU / user the voucher is created under
     * @param log             one line per decision, for the data-gathering log
     * @param netPayable      net payable after TDS for an advance with TDS (what the database stores as the line amount); null otherwise
     * @param tdsAmount       the rounded TDS deducted, for an advance with TDS; null otherwise
     * @param clearPaymentInfo true when the data object's payment-instrument rows must be dropped (Bank: the API request carries none)
     * @param rowAmount       the row amount actually sent when it differs from the data object's (FIFO: the amount the allocation could cover); null = unchanged
     * @param selectDocuments the documents actually adjusted, for the data object's Select Document list, so the tag validation runs on what was sent
     *                        (FIFO and Reference-wise FIFO: the data object has none, the server or the allocation chooses them); null = unchanged
     */
    public record Mapped(ApVoucherCreateRequest request, DocumentInformation alignedDocument, SubLedgerLookupResult subLedger,
                         String referenceSite, ApiVoucherSupport.Owner owner, List<String> log,
                         BigDecimal netPayable, BigDecimal tdsAmount, boolean clearPaymentInfo,
                         BigDecimal rowAmount, List<SelectDocument> selectDocuments) {}

    /** One document taken by an allocation and the amount taken from it. */
    public record AllocationLine(PendingDocument document, BigDecimal amount) {}

    private ApVoucherApiRequestMapper() {}

    /** Maps the data object by its scenario. @throws SkipException for a scenario or shape not mapped yet, or data the API does not offer */
    public static Mapped map(MergedFinanceApVoucherData data, ApiSessionBundle session) {
        return build(data, session, requireSupported(data), false);
    }

    /**
     * A VALID advance request built from the data object of a negative or boundary scenario, tolerant of what that scenario leaves blank
     * (no sub-ledger, no cash/bank ledger, a zero amount), then spoiled the way the scenario describes, so the server is asked to refuse it.
     *
     * @return the request to post and, in {@link Mapped#log()}, what was done to it
     * @throws SkipException when the scenario has no server-side counterpart or the data object is not usable
     */
    public static Mapped negative(MergedFinanceApVoucherData data, ApiSessionBundle session) {
        ApVoucherScenarioType scenario = data.getScenarioType();
        if (!isRefusalScenario(scenario)) {
            throw new SkipException("Skipped - scenario " + scenario + " has no server-side refusal to assert through the API (a client-side or recovery-only check).");
        }
        Mapped m = build(data, session, Kind.ADVANCE_NO_TDS, true);
        ApVoucherCreateRequest r = m.request();
        switch (scenario) {
            case NEG_BLANK_CASHBANK -> { r.setCashBankGLCode(0); m.log().add("  Spoiled: Cash/Bank ledger left blank (cashBankGLCode=0)"); }
            case NEG_BLANK_SUBLEDGER -> { r.setApVoucherDetail(List.of()); m.log().add("  Spoiled: no sub-ledger line"); }
            case BOUND_AMOUNT_MIN_INVALID -> { r.getApVoucherDetail().forEach(l -> l.setAmount(0)); m.log().add("  Spoiled: line amount 0"); }
            case DOC_AMOUNT_NOT_ADJUSTED_INVALID -> {
                r.setOnAccount(false);
                r.getApVoucherDetail().forEach(l -> { l.setAmount(0); l.setApVoucherAdjustmentDetail(null); });
                m.log().add("  Spoiled: document payment (not on account) with nothing adjusted and amount 0");
            }
            default -> throw new SkipException("Skipped - no spoiling defined for " + scenario);
        }
        return m;
    }

    /** True for the scenarios whose point is that the server REFUSES the request; the other negative/boundary ones are positive or client-side only. */
    public static boolean isRefusalScenario(ApVoucherScenarioType scenario) {
        return scenario == ApVoucherScenarioType.NEG_BLANK_CASHBANK || scenario == ApVoucherScenarioType.NEG_BLANK_SUBLEDGER
                || scenario == ApVoucherScenarioType.BOUND_AMOUNT_MIN_INVALID || scenario == ApVoucherScenarioType.DOC_AMOUNT_NOT_ADJUSTED_INVALID;
    }

    private static Mapped build(MergedFinanceApVoucherData data, ApiSessionBundle session, Kind kind, boolean lenient) {
        List<String> log = new ArrayList<>();
        com.gsl.reports.DataFlowLog.start();
        List<SubLedgerInformation> rows = data.getSubLedgerInformationList();
        // A negative scenario may leave the sub-ledger out altogether (an empty list); every other shape needs exactly one row.
        if (data.getDocumentInformation() == null || rows == null || !(rows.size() == 1 || (lenient && rows.isEmpty()))) {
            throw new SkipException("Skipped - the AP Voucher test data is not loaded or does not have exactly one sub-ledger row.");
        }
        SubLedgerInformation row = rows.isEmpty() ? null : rows.get(0);
        DocumentInformation doc = data.getDocumentInformation();

        CashBankType wanted = data.getFixtureOptions() != null && data.getFixtureOptions().getGlType() != null
                ? data.getFixtureOptions().getGlType() : CashBankType.BANK;
        ApiVoucherSupport.Owner owner = ApiVoucherSupport.resolveOwner(session, wanted);
        ApVoucherApiClient ap = session.getApVoucherApiClient();
        String workDate = owner.workDate();
        log.add(ApiVoucherSupport.ownerLine(owner));
        // Data flow: the user-context lookup (sites the API user may use) produced the owner site / OU / user; they are then reused by almost every later call.
        String ownerCall = com.gsl.reports.ApiCallSequence.last();
        String ownerSrc = (ownerCall.isEmpty() ? "" : ownerCall + " · ");
        com.gsl.reports.DataFlowLog.record("Owner site", owner.siteName() + " (code " + owner.siteCode() + ")", ownerSrc + "result.items[] site entry",
                "payload ownerSiteCode + connectedSiteCode; query of doc scheme / ledger / sub-ledger / reference-site / date lookups");
        com.gsl.reports.DataFlowLog.record("Operating unit", owner.ouCode(), ownerSrc + "result.items[] site entry",
                "payload connectedOUCode; query of ledger / sub-ledger / pending-document lookups");
        com.gsl.reports.DataFlowLog.record("API user (employee code)", owner.empCode(), "login token claim (userId) · Create Token",
                "payload empCode; query of ledger / sub-ledger / date-validation lookups");

        List<DocNumberSchemeEntry> schemes = ap.fetchDocNumberSchemes(owner.siteCode(), workDate);
        DocNumberSchemeEntry scheme = ApiVoucherSupport.pickDocScheme(schemes, "AP Voucher", log, VoucherDomain.AP.getMenuShortcode(), owner);
        com.gsl.reports.DataFlowLog.recordFromLastCall("Doc scheme", scheme.getName() + " (code " + scheme.getCode() + ")", "result.items[].code",
                "payload docSchemeCode");

        List<CashBankLedgerLookupResult> ledgers = ap.fetchCashBankLedgers(owner.siteCode(), owner.empCode(), owner.ouCode(), workDate);
        CashBankLedgerLookupResult cashBank = pickCashBank(ledgers, doc.getCashbank(), wanted, owner, log);
        boolean cash = "C".equalsIgnoreCase(cashBank.getSourceType());
        com.gsl.reports.DataFlowLog.recordFromLastCall("Cash/Bank ledger", cashBank.getGlName() + " (glcode " + cashBank.getGlCode() + ", type " + cashBank.getSourceType() + ")",
                "result.items[].glCode / sourceType", "payload cashBankGLCode; payment mode of each line (Cash → 'H')");

        TdsRule rule = kind == Kind.ADVANCE_TDS ? TdsRule.REQUIRED : kind == Kind.ADVANCE_NO_TDS ? TdsRule.FORBIDDEN : TdsRule.ANY;
        List<SubLedgerLookupResult> offeredSls = ap.fetchSubLedgers(owner.siteCode(), owner.ouCode(), owner.empCode(), workDate);
        // A negative scenario must be spoiled in ONE way only, so its sub-ledger is always a valid non-TDS one (the data object's own when it is, else another).
        SubLedgerLookupResult subLedger = lenient ? lenientSubLedger(offeredSls, row, owner) : findSubLedger(offeredSls, row, owner, rule);
        log.add("  Vendor sub-ledger='" + subLedger.getSlName() + "' (slcode=" + subLedger.getSlCode() + ", class type=" + subLedger.getClassType() + ")");
        com.gsl.reports.DataFlowLog.recordFromLastCall("Vendor sub-ledger", subLedger.getSlName() + " (slcode " + subLedger.getSlCode() + ", glcode " + subLedger.getGlCode() + ")",
                "result.items[].slCode / glCode / slName",
                "payload subLedgerCode + subLedgerName + ledgerCode; query of reference-site / pending-document / TDS lookups");

        List<ReferenceSiteLookupResult> refSites = ap.fetchReferenceSites(
                owner.ouCode(), subLedger.getSlCode(), subLedger.getGlCode(), owner.siteCode(), workDate);
        boolean documentKind = kind == Kind.DOC_SELECT || kind == Kind.DOC_FIFO || kind == Kind.DOC_REF_FIFO;
        ReferenceSiteLookupResult refSite = pickReferenceSite(refSites, documentKind ? row.getReferenceSite() : null, owner.siteCode());
        long refSiteCode = refSite != null ? refSite.getCode() : owner.siteCode();
        String refSiteName = refSite != null ? refSite.getName() : owner.siteName();
        com.gsl.reports.DataFlowLog.recordFromLastCall("Reference site", refSiteName + " (code " + refSiteCode + ")"
                        + (refSite == null ? " — none offered, owner site used" : ""), "result.items[].code", "payload referenceSiteCode");

        ap.validateVoucherDate(owner.empCode(), workDate, owner.ouCode());

        double gross = row != null ? row.getAmountDr().doubleValue() : 100.0;   // no row (blank sub-ledger scenario): the figure is irrelevant, the line is removed
        TdsSectionLookupResult tds = null;
        Long journalDocScheme = null;
        List<ApVoucherAdjustmentDetail> adjustments = null;
        BigDecimal rowAmountSent = null;
        List<SelectDocument> allocatedDocuments = null;
        if (kind == Kind.DOC_FIFO || kind == Kind.DOC_REF_FIFO) {
            // The UI lets the server allocate; the API has no allocation call, so the oldest pending documents are taken here, up to the row amount.
            List<PendingDocument> pending = session.getDocumentAdjustmentApiClient().fetchPendingDocuments(
                    DocumentAdjustmentApiClient.MODULE_AP, subLedger.getGlCode(), subLedger.getSlCode(), owner.ouCode(), workDate);
            // FIFO draws oldest-first across the whole pending list, so every document it could draw on must be held by this scenario (the DB data
            // source holds only a few); a document held by another scenario or run means skip, not a silent double use.
            if (!com.gsl.database.DocumentReservationRegistry.reserveAllAllowingOwn("AP FIFO " + subLedger.getSlName(),
                    eligible(pending, null).stream().map(PendingDocument::getDocument_No).toList())) {
                throw new SkipException("Skipped due to lack of data: a pending document of '" + subLedger.getSlName() + "' is held by another scenario or run, so a FIFO set-off cannot be made safely now.");
            }
            String siteFilter = kind == Kind.DOC_REF_FIFO ? refSiteName : null;
            BigDecimal toAllocate = row.getAmountDr();
            if (siteFilter != null) {
                BigDecimal onSite = eligibleTotal(pending, siteFilter);
                if (onSite.signum() <= 0) {
                    throw new SkipException("Skipped due to lack of data: no pending document of '" + subLedger.getSlName() + "' is on reference site '" + siteFilter + "'.");
                }
                if (onSite.compareTo(toAllocate) < 0) {
                    log.add("  Reference site '" + siteFilter + "' has only " + onSite + " pending of the " + toAllocate + " the data object holds; allocating " + onSite);
                    toAllocate = onSite;
                }
            }
            com.gsl.reports.DataFlowLog.recordFromLastCall("Pending documents", pending.size() + " offered", "result.items[] (entCode, entype, pending)",
                    "allocated oldest-first up to the row amount");
            List<AllocationLine> lines = allocate(pending, toAllocate, siteFilter);
            if (lines == null) {
                throw new SkipException("Skipped due to lack of data: the pending documents of '" + subLedger.getSlName() + "' no longer cover " + toAllocate + ".");
            }
            adjustments = adjustmentsOf(lines);
            allocatedDocuments = selectDocumentsOf(lines, row.getLineNo());
            gross = lines.stream().map(AllocationLine::amount).reduce(BigDecimal.ZERO, BigDecimal::add).doubleValue();
            if (toAllocate.compareTo(row.getAmountDr()) != 0) rowAmountSent = toAllocate.setScale(2, RoundingMode.HALF_UP);
            log.add("  Allocated oldest-first across " + lines.size() + " document(s), total " + BigDecimal.valueOf(gross).setScale(2, RoundingMode.HALF_UP)
                    + (siteFilter != null ? " on reference site '" + siteFilter + "'" : ""));
        } else if (kind == Kind.ADVANCE_TDS) {
            long srcCode = subLedger.getSourceCode() > 0 ? subLedger.getSourceCode() : 1;
            List<TdsSectionLookupResult> offered = ap.fetchTdsSection(owner.siteCode(), (int) owner.empCode(), owner.ouCode(), workDate,
                    subLedger.getSlCode(), srcCode);
            tds = pickTdsSection(offered, data.getTdsAndNetPayableList().get(0).getTdsName(), subLedger);
            com.gsl.reports.DataFlowLog.recordFromLastCall("TDS section", tds.getTdsName() + " (code " + tds.getCode() + ", rate " + tds.getTdsRate() + "%)",
                    "result.items[].code / tdsRate", "payload tdsTypeCode + tdsRate; TDS / net-payable calculation");
            journalDocScheme = ap.fetchTdsJournalDocSchemeCode(owner.siteCode());
            com.gsl.reports.DataFlowLog.recordFromLastCall("TDS journal doc scheme", journalDocScheme, "result.items[].code", "payload autoCreatedJournalDocSchemeCode");
            log.add("  TDS section='" + tds.getTdsName() + "' (code=" + tds.getCode() + ", rate=" + tds.getTdsRate() + "%), journal doc scheme=" + journalDocScheme);
        } else if (kind == Kind.DOC_SELECT) {
            List<PendingDocument> pending = session.getDocumentAdjustmentApiClient().fetchPendingDocuments(
                    DocumentAdjustmentApiClient.MODULE_AP, subLedger.getGlCode(), subLedger.getSlCode(), owner.ouCode(), workDate);
            com.gsl.reports.DataFlowLog.recordFromLastCall("Pending documents", pending.size() + " offered", "result.items[] (entCode, entype, pending)",
                    "matched to the data object's selected documents");
            adjustments = adjustmentsFor(data.getSelectDocumentList(), pending, subLedger);
            com.gsl.reports.DataFlowLog.record("Document adjustments", adjustments.size() + " line(s)", "pending documents matched by number",
                    "payload apVoucherDetail[].apVoucherAdjustmentDetail (entCode, entype, adjusted amount)");
            gross = adjustments.stream().mapToDouble(ApVoucherAdjustmentDetail::getAdjustedAmount).sum();
            if (BigDecimal.valueOf(gross).setScale(2, RoundingMode.HALF_UP).compareTo(row.getAmountDr().setScale(2, RoundingMode.HALF_UP)) != 0) {
                throw new SkipException("Skipped - the documents to adjust total " + BigDecimal.valueOf(gross).setScale(2, RoundingMode.HALF_UP)
                        + " but the data object's row amount is " + row.getAmountDr() + " (a document's pending changed since the data was gathered).");
            }
            log.add("  Adjusting " + adjustments.size() + " document(s), total " + BigDecimal.valueOf(gross).setScale(2, RoundingMode.HALF_UP));
        }

        ApVoucherRequestFactory.Inputs inputs = new ApVoucherRequestFactory.Inputs(subLedger, scheme.getCode(), cashBank.getGlCode(), refSiteCode,
                owner.siteCode(), owner.ouCode(), owner.empCode(), workDate, gross, tds, journalDocScheme, adjustments,
                ap.fetchAndBuildUdfValues("FINVCHMAIN"));
        ApVoucherCreateRequest request = ApVoucherRequestFactory.create(inputs, String.valueOf(System.nanoTime()));
        request.setRemarks(doc.getRemarks());
        if (cash) {
            // The validator expects a Cash GL line to be saved as payment mode 'H'; the factory defaults every line to 'C' (Bank).
            request.getApVoucherDetail().forEach(l -> l.setPaymentMode("H"));
        }

        BigDecimal net = null;
        BigDecimal tdsAmt = null;
        if (tds != null) {
            BigDecimal[] t = tdsFor(gross, tds.getTdsRate());
            tdsAmt = t[0];
            net = t[1];
        }
        LocalDate date = LocalDate.parse(workDate.substring(0, 10));
        DocumentInformation aligned = new DocumentInformation(doc.getTestCaseId(), owner.siteName(), scheme.getName(),
                cashBank.getGlName(), doc.getRemarks(), date, null, documentKind ? "No" : "Yes");
        return new Mapped(request, aligned, subLedger, refSiteName, owner, log, net, tdsAmt, !cash, rowAmountSent, allocatedDocuments);
    }

    /**
     * For a negative scenario: the data object's sub-ledger when the API offers it and it is not TDS-applicable, otherwise any non-TDS one. A TDS vendor
     * would make the server refuse for a TDS reason and hide the defect the scenario is about; the swap is the scenario's own concern, so it is not an error.
     */
    public static SubLedgerLookupResult lenientSubLedger(List<SubLedgerLookupResult> offered, SubLedgerInformation row, ApiVoucherSupport.Owner owner) {
        if (row != null && row.getSubLedger() != null && !row.getSubLedger().isBlank()) {
            try {
                SubLedgerLookupResult own = findSubLedger(offered, row, owner, TdsRule.ANY);
                if (!own.isTdsApplicable()) return own;
            } catch (SkipException notOffered) {
                // fall through to any valid sub-ledger
            }
        }
        return anyNonTdsSubLedger(offered, owner);
    }

    /** The first supplier sub-ledger the API offers that is not TDS-applicable (any non-TDS one when no supplier is offered); skips when none. */
    static SubLedgerLookupResult anyNonTdsSubLedger(List<SubLedgerLookupResult> offered, ApiVoucherSupport.Owner owner) {
        return offered.stream().filter(s -> !s.isTdsApplicable() && "S".equalsIgnoreCase(s.getClassType())).findFirst()
                .or(() -> offered.stream().filter(s -> !s.isTdsApplicable()).findFirst())
                .orElseThrow(() -> new SkipException("Skipped due to lack of data: no non-TDS sub-ledger is offered to the API user at site '" + owner.siteName() + "'."));
    }

    // ─── Oldest-first allocation (FIFO) ─────────────────────────────────────

    /** The pending documents that count for an allocation: credit-side (AP bills), non-zero pending, and on {@code siteName} when one is given. */
    private static List<PendingDocument> eligible(List<PendingDocument> pending, String siteName) {
        return pending.stream()
                .filter(p -> p.getPending() != null && p.getPending().signum() != 0)
                .filter(p -> p.getDebit_Credit() == null || "C".equalsIgnoreCase(p.getDebit_Credit()))
                .filter(p -> siteName == null || siteName.equalsIgnoreCase(p.getRef_Admsite_Name()))
                .toList();
    }

    /** Total pending of the documents an allocation could draw on (absolute values, as the API reports an AP bill's pending as a negative figure). */
    public static BigDecimal eligibleTotal(List<PendingDocument> pending, String siteName) {
        return eligible(pending, siteName).stream().map(p -> p.getPending().abs()).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Takes documents oldest-first (by document date, then document number) and draws from each up to its pending until {@code amount} is covered, the
     * last one partially. Pure: no API call, so the ordering and the arithmetic are unit-tested.
     *
     * @param siteName when not null, only documents on that reference site count
     * @return the lines taken, or {@code null} when the eligible documents together do not cover {@code amount}
     */
    public static List<AllocationLine> allocate(List<PendingDocument> pending, BigDecimal amount, String siteName) {
        List<PendingDocument> ordered = new ArrayList<>(eligible(pending, siteName));
        ordered.sort(java.util.Comparator
                .comparing((PendingDocument p) -> dateOf(p.getDocument_Date()), java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder()))
                .thenComparing(p -> p.getDocument_No() == null ? "" : p.getDocument_No()));
        List<AllocationLine> out = new ArrayList<>();
        BigDecimal remaining = amount;
        for (PendingDocument p : ordered) {
            if (remaining.signum() <= 0) break;
            BigDecimal take = p.getPending().abs().min(remaining);
            out.add(new AllocationLine(p, take));
            remaining = remaining.subtract(take);
        }
        return remaining.signum() > 0 ? null : out;
    }

    private static LocalDate dateOf(String iso) {
        if (iso == null || iso.length() < 10) return null;
        try {
            return LocalDate.parse(iso.substring(0, 10));
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static List<ApVoucherAdjustmentDetail> adjustmentsOf(List<AllocationLine> lines) {
        List<ApVoucherAdjustmentDetail> out = new ArrayList<>();
        for (AllocationLine l : lines) {
            double adjusted = l.amount().doubleValue();
            out.add(ApVoucherAdjustmentDetail.builder()
                    .docCode(Long.parseLong(l.document().getEntCode()))
                    .documentType(l.document().getEntype())
                    .actualAmount(l.document().getPending().abs().doubleValue())
                    .adjustedAmount(adjusted)
                    .invoiceAdjustedAmountAfterDiscount(adjusted)
                    .build());
        }
        return out;
    }

    /** The data object's Select Document rows for what was allocated, so the tag validation compares the database with what was really adjusted. */
    private static List<SelectDocument> selectDocumentsOf(List<AllocationLine> lines, String lineNo) {
        List<SelectDocument> out = new ArrayList<>();
        for (AllocationLine l : lines) {
            PendingDocument d = l.document();
            out.add(new SelectDocument("API", lineNo, d.getDocument_No(), dateOf(d.getDocument_Date()), d.getEntype(), d.getRefNo(), null,
                    d.getRef_Admsite_Name(), l.amount().setScale(2, RoundingMode.HALF_UP)));
        }
        return out;
    }

    /**
     * The shape of the data object, or a skip with the reason when it is not one this mapper builds.
     *
     * @return the kind to build
     */
    public static Kind requireSupported(MergedFinanceApVoucherData data) {
        if (data.getDocumentInformation() == null || data.getSubLedgerInformationList() == null || data.getSubLedgerInformationList().isEmpty()) {
            throw new SkipException("Skipped - the AP Voucher test data was not loaded (no document information or sub-ledger rows).");
        }
        if (data.getSubLedgerInformationList().size() != 1) {
            throw new SkipException("Skipped - the API mapper handles one sub-ledger row; the data has "
                    + data.getSubLedgerInformationList().size() + ".");
        }
        ApVoucherScenarioType scenario = data.getScenarioType();
        // The two positive boundary scenarios are plain advances without TDS (the smallest valid amount; a blank Reference, which the API request never carries).
        if ((scenario == ApVoucherScenarioType.ADVANCE_NO_TDS || scenario == ApVoucherScenarioType.BOUND_AMOUNT_MIN_VALID
                || scenario == ApVoucherScenarioType.BLANK_REFERENCE_ALLOWED) && data.isOnAccount() && !data.isTdsProvided()) {
            return Kind.ADVANCE_NO_TDS;
        }
        if ((scenario == ApVoucherScenarioType.DOC_FIFO || scenario == ApVoucherScenarioType.DOC_REFERENCE_SITEWISE_FIFO)
                && !data.isOnAccount() && !data.isTdsProvided()) {
            if (data.getAdjustmentMismatchPlan() != null) {
                throw new SkipException("Skipped - the amount-mismatch confirmation exists only in the UI.");
            }
            return scenario == ApVoucherScenarioType.DOC_FIFO ? Kind.DOC_FIFO : Kind.DOC_REF_FIFO;
        }
        if (scenario == ApVoucherScenarioType.ADVANCE_WITH_TDS && data.isOnAccount() && data.isTdsProvided()) {
            List<TdsAndNetPayable> rows = data.getTdsAndNetPayableList();
            if (rows == null || rows.size() != 1) {
                throw new SkipException("Skipped - the API mapper handles one TDS row; the data has " + (rows == null ? 0 : rows.size()) + ".");
            }
            TdsAndNetPayable r = rows.get(0);
            if (r.getGrossPayable() == null || r.getTdsApplicableAmount() == null || r.getGrossPayable().compareTo(r.getTdsApplicableAmount()) != 0) {
                throw new SkipException("Skipped - the API request always deducts TDS on the full gross; this row's TDS-applicable amount ("
                        + r.getTdsApplicableAmount() + ") differs from the gross (" + r.getGrossPayable() + "), a partial-TDS behaviour not mapped yet.");
            }
            return Kind.ADVANCE_TDS;
        }
        if (scenario == ApVoucherScenarioType.DOC_SELECT_DOCUMENT && !data.isOnAccount() && !data.isTdsProvided()) {
            if (data.getAdjustmentMismatchPlan() != null) {
                throw new SkipException("Skipped - the amount-mismatch confirmation exists only in the UI.");
            }
            if (data.getSelectDocumentList() == null || data.getSelectDocumentList().isEmpty()) {
                throw new SkipException("Skipped - the Select Document data has no documents to adjust.");
            }
            return Kind.DOC_SELECT;
        }
        throw new SkipException("Skipped - the API mapper does not build scenario " + scenario + " yet (onAccount=" + data.isOnAccount()
                + ", tdsProvided=" + data.isTdsProvided() + ").");
    }

    /** TDS and net payable the way the request builds them: tds = gross x rate / 100 at 2 decimals, deducted rounded UP to a whole rupee, net = gross - that. {@code [deducted, net]}, scale 2. */
    public static BigDecimal[] tdsFor(double gross, double ratePercent) {
        double raw = BigDecimal.valueOf(gross * ratePercent / 100.0).setScale(2, RoundingMode.HALF_UP).doubleValue();   // the same 2-decimal figure the request carries
        double rounded = Math.ceil(raw);   // the server rounds the whole-rupee deduction UP (live: 2.22 -> 3)
        return new BigDecimal[] {BigDecimal.valueOf(rounded).setScale(2, RoundingMode.HALF_UP),
                BigDecimal.valueOf(gross - rounded).setScale(2, RoundingMode.HALF_UP)};
    }

    /** The TDS section whose name equals the data object's, else a skip naming what the API offers. */
    public static TdsSectionLookupResult pickTdsSection(List<TdsSectionLookupResult> offered, String wantedName, SubLedgerLookupResult subLedger) {
        return offered.stream().filter(s -> s.getTdsName() != null && s.getTdsName().equalsIgnoreCase(wantedName)).findFirst()
                .orElseThrow(() -> new SkipException("Skipped due to lack of data: TDS section '" + wantedName + "' chosen for '" + subLedger.getSlName()
                        + "' is not offered by the API. Offered: " + offered.stream().map(TdsSectionLookupResult::getTdsName).collect(Collectors.joining(", ", "[", "]"))));
    }

    /**
     * One adjustment per document the data object lists, taken from the sub-ledger's pending documents as the API reports them (the API needs the
     * document code and type, which the data object does not carry). The adjusted amount is the data object's, so the request adjusts exactly what the
     * database validation expects.
     */
    public static List<ApVoucherAdjustmentDetail> adjustmentsFor(List<SelectDocument> wanted, List<PendingDocument> pending, SubLedgerLookupResult subLedger) {
        List<ApVoucherAdjustmentDetail> out = new ArrayList<>();
        for (SelectDocument sd : wanted) {
            PendingDocument pd = pending.stream().filter(p -> p.getDocument_No() != null && p.getDocument_No().equalsIgnoreCase(sd.getDocumentNumber()))
                    .findFirst().orElseThrow(() -> new SkipException("Skipped due to lack of data: document " + sd.getDocumentNumber()
                            + " is no longer pending for '" + subLedger.getSlName() + "' (" + pending.size() + " pending)."));
            double adjusted = sd.getAdjustmentAmount().doubleValue();
            out.add(ApVoucherAdjustmentDetail.builder()
                    .docCode(Long.parseLong(pd.getEntCode()))
                    .documentType(pd.getEntype())
                    .actualAmount(pd.getPending().abs().doubleValue())
                    .adjustedAmount(adjusted)
                    .invoiceAdjustedAmountAfterDiscount(adjusted)
                    .build());
        }
        return out;
    }

    /** The reference site named by the data object when the lookup offers it, else the owner site, else the first offered; null when none is offered. */
    public static ReferenceSiteLookupResult pickReferenceSite(List<ReferenceSiteLookupResult> offered, String wantedName, int ownerSiteCode) {
        if (wantedName != null) {
            Optional<ReferenceSiteLookupResult> named = offered.stream().filter(s -> wantedName.equalsIgnoreCase(s.getName())).findFirst();
            if (named.isPresent()) return named.get();
        }
        return offered.stream().filter(s -> s.getCode() == ownerSiteCode).findFirst().orElseGet(() -> offered.isEmpty() ? null : offered.get(0));
    }

    /** The data object's ledger when the API offers it at the owner site, otherwise the first ledger of the wanted kind (logged). */
    public static CashBankLedgerLookupResult pickCashBank(List<CashBankLedgerLookupResult> ledgers, String wantedName, CashBankType type,
                                                          ApiVoucherSupport.Owner owner, List<String> log) {
        Optional<CashBankLedgerLookupResult> named = wantedName == null ? Optional.empty()
                : ledgers.stream().filter(l -> wantedName.equalsIgnoreCase(l.getGlName())).findFirst();
        if (named.isPresent()) {
            log.add("  Cash/Bank GL='" + named.get().getGlName() + "' (glcode=" + named.get().getGlCode() + ", as chosen by the data source)");
            return named.get();
        }
        log.add("  Cash/Bank GL '" + wantedName + "' chosen by the data source is not offered at site '" + owner.siteName() + "'; using one the API offers");
        return ApiVoucherSupport.pickCashBank(ledgers, type, owner, "AP Voucher", log);
    }

    /** {@link #findSubLedger(List, SubLedgerInformation, ApiVoucherSupport.Owner, TdsRule)} for a no-TDS advance (TDS vendors are skipped). */
    public static SubLedgerLookupResult findSubLedger(List<SubLedgerLookupResult> offered, SubLedgerInformation row, ApiVoucherSupport.Owner owner) {
        return findSubLedger(offered, row, owner, TdsRule.FORBIDDEN);
    }

    /**
     * The sub-ledger the data object names, as the API offers it (by name, else by slid). Skips when it is not offered, or when its TDS flag does not
     * fit the scenario: a no-TDS advance cannot post to a TDS-applicable vendor (the data source does not filter them; the UI grid copes), and an advance
     * with TDS needs one. The vendor is reported, never silently swapped.
     */
    public static SubLedgerLookupResult findSubLedger(List<SubLedgerLookupResult> offered, SubLedgerInformation row,
                                                      ApiVoucherSupport.Owner owner, TdsRule rule) {
        // Two sub-ledgers can share a name (live: "AARUCHI FASHIONS PRIVATE LIMITED" is slCode 193 tdsApp=YES and slCode 206 tdsApp=NO), so the first
        // name match is not necessarily the party the data source chose. Prefer the one whose slid is the data object's, then the one that fits the
        // scenario's TDS rule, then any name match, and only then a slid-only match.
        List<SubLedgerLookupResult> byName = offered.stream()
                .filter(s -> s.getSlName() != null && s.getSlName().equalsIgnoreCase(row.getSubLedger())).collect(java.util.stream.Collectors.toList());
        SubLedgerLookupResult sl = byName.stream().filter(s -> s.getSlid() != null && s.getSlid().equalsIgnoreCase(row.getId())).findFirst()
                .or(() -> byName.stream().filter(s -> rule == TdsRule.REQUIRED ? s.isTdsApplicable() : rule == TdsRule.FORBIDDEN ? !s.isTdsApplicable() : true).findFirst())
                .or(() -> byName.stream().findFirst())
                .or(() -> offered.stream().filter(s -> s.getSlid() != null && s.getSlid().equalsIgnoreCase(row.getId())).findFirst())
                .orElseThrow(() -> new SkipException("Skipped due to lack of data: sub-ledger '" + row.getSubLedger() + "' chosen from the DB is not offered to the API user at site '"
                        + owner.siteName() + "' (" + offered.size() + " offered)."));
        if (rule == TdsRule.FORBIDDEN && sl.isTdsApplicable()) {
            throw new SkipException("Skipped - sub-ledger '" + sl.getSlName() + "' is TDS-applicable; a no-TDS advance cannot be posted to it through the API.");
        }
        if (rule == TdsRule.REQUIRED && !sl.isTdsApplicable()) {
            throw new SkipException("Skipped - sub-ledger '" + sl.getSlName() + "' is not TDS-applicable in the API lookup, so no TDS section applies to it.");
        }
        return sl;
    }
}
