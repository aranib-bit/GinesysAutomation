package com.gsl.api.integration;

import com.gsl.api.client.ArVoucherApiClient;
import com.gsl.api.client.DocSchemeSelector;
import com.gsl.api.client.DocumentAdjustmentApiClient;
import com.gsl.api.core.ApiSessionBundle;
import com.gsl.api.integration.ApVoucherApiRequestMapper.AllocationLine;
import com.gsl.api.model.apvoucher.ApVoucherAdjustmentDetail;
import com.gsl.api.model.arvoucher.ArVoucherCreateRequest;
import com.gsl.api.model.arvoucher.ArVoucherDetailLine;
import com.gsl.api.model.common.CashBankLedgerLookupResult;
import com.gsl.api.model.common.DocNumberSchemeEntry;
import com.gsl.api.model.common.ReferenceSiteLookupResult;
import com.gsl.api.model.common.SubLedgerLookupResult;
import com.gsl.api.model.documentadjustment.PendingDocument;
import com.gsl.api.webapi.factory.ArVoucherRequestFactory;
import com.gsl.enums.AdjustmentType;
import com.gsl.enums.CashBankType;
import com.gsl.testdata.Finance.Operations.Vouchers.ARVoucher.DocumentInformation;
import com.gsl.testdata.Finance.Operations.Vouchers.ARVoucher.SelectDocument;
import com.gsl.testdata.Finance.Operations.Vouchers.ARVoucher.SubLedgerInformation;
import com.gsl.testdata.dto.MergedFinanceArVoucherData;
import com.gsl.utils.dataprovider.fixture.finance.ArVoucherScenarioType;
import com.gsl.utils.dataprovider.source.finance.ApiVoucherSupport;
import org.testng.SkipException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Turns an AR Voucher test-data object (names only, chosen by the data source) into a WebAPI create request: the AR twin of
 * {@link ApVoucherApiRequestMapper}. Names are looked up again through the API as the API user sees them (owner site, Cash/Bank ledger, doc scheme,
 * sub-ledger, reference site, pending documents) and the codes of what was found go into the request; anything the API user is not offered skips the
 * scenario with the reason.
 *
 * <p>Supported: a receipt without adjustment, and a receipt adjusting pending documents by Select Document, FIFO set-off or Reference-site-wise FIFO.
 * The adjustment goes into {@code arVoucherAdjustmentDetail} in the same shape the AP request uses (docCode, documentType, actualAmount,
 * adjustedAmount ...); that AR shape is unconfirmed by a capture, so a server refusal of it is reported rather than hidden.
 */
public final class ArVoucherApiRequestMapper {

    /** What the data object asks for. */
    public enum Kind { NO_ADJUSTMENT, DOC_SELECT, DOC_FIFO, DOC_REF_FIFO }

    /** The request, the header as the API will hold it, and the decisions taken ({@code selectDocuments}: what was really adjusted, null when nothing). */
    public record Mapped(ArVoucherCreateRequest request, DocumentInformation alignedDocument, SubLedgerLookupResult subLedger, String referenceSite,
                         ApiVoucherSupport.Owner owner, List<String> log, BigDecimal rowAmount, List<SelectDocument> selectDocuments,
                         List<String> referenceSites) {}

    private ArVoucherApiRequestMapper() {}

    public static Kind requireSupported(MergedFinanceArVoucherData data) {
        if (data.getDocumentInformation() == null || data.getSubLedgerInformationList() == null || data.getSubLedgerInformationList().isEmpty()) {
            throw new SkipException("Skipped - the AR Voucher test data was not loaded (no document information or sub-ledger rows).");
        }
        ArVoucherScenarioType t = data.getScenarioType();
        SubLedgerInformation row = data.getSubLedgerInformationList().get(0);
        AdjustmentType adj = row.getAdjustmentType();
        for (SubLedgerInformation other : data.getSubLedgerInformationList()) {
            if (other.getAdjustmentType() != adj) {
                throw new SkipException("Skipped - the sub-ledger rows use different adjustment types (" + adj + " and " + other.getAdjustmentType()
                        + "); the AR API mapper builds one kind per voucher.");
            }
        }
        if (t == ArVoucherScenarioType.DOC_NO_ADJUSTMENT || t == ArVoucherScenarioType.BOUND_AMOUNT_MIN_VALID) {
            return Kind.NO_ADJUSTMENT;
        }
        if (t == ArVoucherScenarioType.SELECT_DOCUMENT || adj == AdjustmentType.SELECT_DOCUMENT) {
            if (data.getSelectDocumentList() == null || data.getSelectDocumentList().isEmpty()) {
                throw new SkipException("Skipped - the Select Document data has no documents to adjust.");
            }
            return Kind.DOC_SELECT;
        }
        if (t == ArVoucherScenarioType.FIFO_SETOFF || adj == AdjustmentType.FIFO_SETOFF) return Kind.DOC_FIFO;
        if (t == ArVoucherScenarioType.REFERENCE_SITEWISE_FIFO || adj == AdjustmentType.REFERENCE_SITEWISE_FIFO_SETOFF) return Kind.DOC_REF_FIFO;
        throw new SkipException("Skipped - the AR API mapper does not build scenario " + t + " yet.");
    }

    public static Mapped map(MergedFinanceArVoucherData data, ApiSessionBundle session) {
        return build(data, session, requireSupported(data), false);
    }

    /** True for the scenarios whose point is that the server REFUSES the request. */
    public static boolean isRefusalScenario(ArVoucherScenarioType t) {
        return t == ArVoucherScenarioType.NEG_BLANK_CASHBANK || t == ArVoucherScenarioType.NEG_BLANK_SUBLEDGER
                || t == ArVoucherScenarioType.BOUND_AMOUNT_MIN_INVALID;
    }

    /** A valid request for a receipt without adjustment, then spoiled in the ONE way the scenario names; the server must refuse it. */
    public static Mapped negative(MergedFinanceArVoucherData data, ApiSessionBundle session) {
        ArVoucherScenarioType t = data.getScenarioType();
        if (data.getDocumentInformation() == null) {
            throw new SkipException("Skipped - the AR Voucher test data was not loaded (no document information).");
        }
        Mapped m = build(data, session, Kind.NO_ADJUSTMENT, true);
        ArVoucherCreateRequest r = m.request();
        switch (t) {
            case NEG_BLANK_CASHBANK -> { r.setCashBankGLCode(0); m.log().add("  Spoiled: Cash/Bank ledger left blank (cashBankGLCode=0)"); }
            case NEG_BLANK_SUBLEDGER -> { r.setArVoucherDetail(List.of()); m.log().add("  Spoiled: no sub-ledger line"); }
            case BOUND_AMOUNT_MIN_INVALID -> { r.getArVoucherDetail().forEach(l -> l.setAmount(0)); m.log().add("  Spoiled: line amount 0"); }
            default -> throw new SkipException("Skipped - no spoiling defined for " + t);
        }
        return m;
    }

    private static Mapped build(MergedFinanceArVoucherData data, ApiSessionBundle session, Kind kind, boolean lenient) {
        List<String> log = new ArrayList<>();
        ArVoucherApiClient ar = session.getArVoucherApiClient();
        DocumentInformation doc = data.getDocumentInformation();
        List<SubLedgerInformation> rows = data.getSubLedgerInformationList();
        SubLedgerInformation row0 = rows == null || rows.isEmpty() ? null : rows.get(0);
        if (row0 == null && !lenient) {
            throw new SkipException("Skipped - the AR Voucher test data has no sub-ledger row.");
        }

        // Owner site + header Cash/Bank ledger: the first kind of site that offers the data object's ledger by name.
        CashBankLedgerLookupResult header = null;
        ApiVoucherSupport.Owner owner = null;
        for (CashBankType type : new CashBankType[]{CashBankType.BANK, CashBankType.CASH}) {
            ApiVoucherSupport.Owner o;
            try {
                o = ApiVoucherSupport.resolveOwner(session, type);
            } catch (SkipException noSite) {
                continue;
            }
            List<CashBankLedgerLookupResult> ledgers = ar.fetchCashBankLedgers(o.siteCode(), o.empCode(), o.ouCode(), o.workDate());
            Optional<CashBankLedgerLookupResult> hit = ledgers.stream().filter(l -> doc.getCashbank() == null || doc.getCashbank().isBlank()
                    || doc.getCashbank().trim().equalsIgnoreCase(l.getGlName() == null ? null : l.getGlName().trim())).findFirst();
            if (hit.isPresent()) {
                header = hit.get();
                owner = o;
                break;
            }
        }
        if (header == null) {
            throw new SkipException("Skipped due to lack of data: Cash/Bank ledger '" + doc.getCashbank() + "' chosen for this voucher is not offered to the API user.");
        }
        boolean cash = "C".equalsIgnoreCase(header.getSourceType());
        String workDate = owner.workDate();
        log.add(ApiVoucherSupport.ownerLine(owner));
        log.add("  Cash/Bank GL='" + header.getGlName() + "' (glcode=" + header.getGlCode() + ", " + (cash ? "Cash" : "Bank") + ")");

        List<DocNumberSchemeEntry> schemes = ar.fetchDocNumberSchemes(owner.siteCode(), workDate);
        DocNumberSchemeEntry scheme;
        try {
            scheme = DocSchemeSelector.select(schemes, doc.getVoucherno(), ApiVoucherSupport.PREFERRED_DOC_SCHEME_NAME, "AR Voucher");
        } catch (RuntimeException notOffered) {
            throw new SkipException("Skipped due to lack of data: doc scheme '" + doc.getVoucherno() + "' is not offered to the API user (" + notOffered.getMessage() + ").");
        }
        if (scheme == null) throw new SkipException("Skipped due to lack of data: no AR Voucher doc scheme is offered to the API user.");
        log.add("  Doc scheme='" + scheme.getName() + "' (code=" + scheme.getCode() + ")");

        ar.validateVoucherDate(owner.empCode(), workDate, owner.ouCode());
        List<com.gsl.api.model.udf.UdfValueEntry> udfValues = ar.fetchAndBuildUdfValues("FINVCHMAIN");
        // One request line per sub-ledger row of the data object (a lenient negative scenario may carry none: one line built from defaults).
        int rowCount = Math.max(1, rows == null ? 0 : rows.size());
        ArVoucherCreateRequest firstRequest = null;
        SubLedgerLookupResult firstSubLedger = null;
        String firstRefSiteName = null;
        BigDecimal firstRowAmountSent = null;
        List<SelectDocument> allDocuments = null;
        List<ArVoucherDetailLine> allLines = new ArrayList<>();
        List<String> refSiteNames = new ArrayList<>();
        for (int rowIndex = 0; rowIndex < rowCount; rowIndex++) {
            final SubLedgerInformation row = rows == null || rows.isEmpty() ? null : rows.get(rowIndex);
            if (rowCount > 1) log.add("  Sub-ledger line " + (rowIndex + 1) + " of " + rowCount);
            List<SubLedgerLookupResult> offeredSls = ar.fetchSubLedgers(owner.siteCode(), owner.ouCode(), owner.empCode(), workDate);
            SubLedgerLookupResult subLedger;
            if (lenient && row == null) {
                // a negative scenario may carry no row at all: any offered customer will do, the spoil is the only thing wrong with the request
                subLedger = offeredSls.stream().filter(s -> "C".equalsIgnoreCase(s.getClassType())).findFirst().or(() -> offeredSls.stream().findFirst())
                        .orElseThrow(() -> new SkipException("Skipped due to lack of data: the API offers no sub-ledger."));
            } else {
                subLedger = findSubLedger(offeredSls, row, owner);
            }
            log.add("  Customer sub-ledger='" + subLedger.getSlName() + "' (slcode=" + subLedger.getSlCode() + ", class type=" + subLedger.getClassType() + ")");

            List<ReferenceSiteLookupResult> refSites = ar.fetchReferenceSites(owner.ouCode(), subLedger.getSlCode(), subLedger.getGlCode(), owner.siteCode(), workDate);
            boolean documentKind = kind != Kind.NO_ADJUSTMENT;
            ReferenceSiteLookupResult refSite = ApVoucherApiRequestMapper.pickReferenceSite(refSites, documentKind && row != null ? row.getReferenceSite() : null, owner.siteCode());
            long refSiteCode = refSite != null ? refSite.getCode() : owner.siteCode();
            String refSiteName = refSite != null ? refSite.getName() : owner.siteName();



            double amount = row == null || row.getAmountCr() == null ? 100.0 : row.getAmountCr().doubleValue();
            List<ApVoucherAdjustmentDetail> adjustments = null;
            List<SelectDocument> allocatedDocuments = null;
            BigDecimal rowAmountSent = null;
            if (kind == Kind.DOC_SELECT) {
                List<PendingDocument> pending = pending(session, subLedger, owner, workDate);
                List<SelectDocument> rowDocs = rows.size() > 1
                        ? data.getSelectDocumentList().stream().filter(d -> row.getLineNo() != null && row.getLineNo().equalsIgnoreCase(d.getLineNo())).toList()
                        : data.getSelectDocumentList();
                if (rowDocs.isEmpty()) {
                    throw new SkipException("Skipped - the Select Document data has no documents for sub-ledger line " + row.getLineNo() + ".");
                }
                adjustments = adjustmentsFor(rowDocs, pending, subLedger);
                amount = adjustments.stream().mapToDouble(ApVoucherAdjustmentDetail::getAdjustedAmount).sum();
                log.add("  Adjusting " + adjustments.size() + " document(s), total " + BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP));
                // Grid:GREATER / Grid:LESS scenarios (SD_GRID_*): the grid Cr is deliberately 1.00 off the document total. The UI confirms the mismatch and
                // saves a voucher of the GRID amount (finvchmain.damount); the API request must carry the same header amount, not the document total.
                if (row != null && row.getAmountCr() != null && data.getGridRelation() != null
                        && data.getGridRelation() != com.gsl.utils.dataprovider.fixture.finance.SelectDocumentVariant.GridRelation.EQUAL) {
                    BigDecimal grid = row.getAmountCr().setScale(2, RoundingMode.HALF_UP);
                    BigDecimal docs = BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP);
                    if (grid.compareTo(docs) < 0) {
                        fitAdjustmentsTo(adjustments, grid);
                        log.add("  Grid:" + data.getGridRelation() + " - grid amount " + grid + " is below the document total " + docs
                                + "; adjustments reduced to the grid amount (the UI's confirmed outcome)");
                    } else if (grid.compareTo(docs) > 0) {
                        log.add("  Grid:" + data.getGridRelation() + " - grid amount " + grid + " is above the document total " + docs
                                + "; voucher amount is the grid amount, adjustments stay at the document total");
                    }
                    amount = grid.doubleValue();
                }
            } else if (kind == Kind.DOC_FIFO || kind == Kind.DOC_REF_FIFO) {
                List<PendingDocument> pending = pending(session, subLedger, owner, workDate);
                if (!com.gsl.database.DocumentReservationRegistry.reserveAllAllowingOwn("AR FIFO " + subLedger.getSlName(),
                        eligible(pending, null).stream().map(PendingDocument::getDocument_No).toList())) {
                    throw new SkipException("Skipped due to lack of data: a pending document of '" + subLedger.getSlName() + "' is held by another scenario or run, so a FIFO set-off cannot be made safely now.");
                }
                String siteFilter = kind == Kind.DOC_REF_FIFO ? refSiteName : null;
                BigDecimal toAllocate = row.getAmountCr() == null ? BigDecimal.valueOf(100) : row.getAmountCr();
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
                List<AllocationLine> lines = allocate(pending, toAllocate, siteFilter);
                if (lines == null) {
                    throw new SkipException("Skipped due to lack of data: the pending documents of '" + subLedger.getSlName() + "' no longer cover " + toAllocate + ".");
                }
                adjustments = adjustmentsOf(lines);
                allocatedDocuments = selectDocumentsOf(lines, row.getLineNo());
                amount = lines.stream().map(AllocationLine::amount).reduce(BigDecimal.ZERO, BigDecimal::add).doubleValue();
                if (toAllocate.compareTo(row.getAmountCr() == null ? toAllocate : row.getAmountCr()) != 0) rowAmountSent = toAllocate.setScale(2, RoundingMode.HALF_UP);
                log.add("  Allocated oldest-first across " + lines.size() + " document(s), total " + BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP)
                        + (siteFilter != null ? " on reference site '" + siteFilter + "'" : ""));
            }

            ArVoucherRequestFactory.Inputs inputs = new ArVoucherRequestFactory.Inputs(subLedger, refSiteCode, refSiteName, scheme.getCode(), header.getGlCode(),
                    owner.siteCode(), owner.ouCode(), owner.empCode(), workDate, amount, udfValues);
            ArVoucherCreateRequest request = ArVoucherRequestFactory.create(inputs, String.valueOf(System.nanoTime()));
            request.setReference(doc.getReference());
            request.setRemarks(doc.getRemarks());
            com.gsl.testdata.Finance.Operations.Vouchers.ARVoucher.PaymentInformation pay = data.getPaymentInformationList() == null || data.getPaymentInformationList().isEmpty()
                    ? null : data.getPaymentInformationList().get(Math.min(rowIndex, data.getPaymentInformationList().size() - 1));
            for (ArVoucherDetailLine l : request.getArVoucherDetail()) {
                if (cash) l.setPaymentMode("H");
                if (!cash && pay != null && pay.getPaymentMode() != null) {
                    l.setPaymentMode(pay.getPaymentMode().dbCode());
                    if (pay.getPaymentMode() == com.gsl.enums.PaymentSelectionType.CHEQUE || pay.getPaymentMode() == com.gsl.enums.PaymentSelectionType.NEFT_RTGS) {
                        l.setInstrumentNumber(pay.getInstrumentNo());
                        l.setInstrumentDate(instrumentDate(pay.getInstrumentDate(), workDate));
                        if (pay.getDrawnOn() != null && !pay.getDrawnOn().isBlank()) l.setDrawnOn(pay.getDrawnOn());
                        if (pay.getReference() != null && !pay.getReference().isBlank()) l.setPaymentReference(pay.getReference());
                    }
                }
                l.setLedgerNarration(row == null || row.getLedgerNarration() == null ? "" : row.getLedgerNarration());
                if (adjustments != null) l.setArVoucherAdjustmentDetail(adjustments);
            }

            if (firstRequest == null) {
                firstRequest = request;
                firstSubLedger = subLedger;
                firstRefSiteName = refSiteName;
                firstRowAmountSent = rowAmountSent;
            }
            allLines.addAll(request.getArVoucherDetail());
            refSiteNames.add(refSiteName);
            if (allocatedDocuments != null) {
                if (allDocuments == null) allDocuments = new ArrayList<>();
                allDocuments.addAll(allocatedDocuments);
            }
        }
        ArVoucherCreateRequest request = firstRequest;
        request.setArVoucherDetail(allLines);
        if (rowCount > 1) firstRowAmountSent = null;
        LocalDate date = LocalDate.parse(workDate.substring(0, 10));
        DocumentInformation aligned = new DocumentInformation(doc.getTestCaseId(), owner.siteName(), scheme.getName(), header.getGlName(), doc.getRemarks(), date,
                doc.getReference());
        return new Mapped(request, aligned, firstSubLedger, firstRefSiteName, owner, log, firstRowAmountSent, allDocuments, refSiteNames);
    }

    // ── helpers ──

    /** The sub-ledger the data object names, as the API offers it: the one with its slid among the name matches, else any name match, else a slid-only match. */
    public static SubLedgerLookupResult findSubLedger(List<SubLedgerLookupResult> offered, SubLedgerInformation row, ApiVoucherSupport.Owner owner) {
        List<SubLedgerLookupResult> byName = offered.stream()
                .filter(s -> s.getSlName() != null && s.getSlName().equalsIgnoreCase(row.getSubLedger())).collect(java.util.stream.Collectors.toList());
        return byName.stream().filter(s -> s.getSlid() != null && s.getSlid().equalsIgnoreCase(row.getId())).findFirst()
                .or(() -> byName.stream().findFirst())
                .or(() -> offered.stream().filter(s -> s.getSlid() != null && s.getSlid().equalsIgnoreCase(row.getId())).findFirst())
                .orElseThrow(() -> new SkipException("Skipped due to lack of data: sub-ledger '" + row.getSubLedger() + "' chosen from the data source is not offered to the API user at site '"
                        + owner.siteName() + "' (" + offered.size() + " offered)."));
    }

    private static List<PendingDocument> pending(ApiSessionBundle session, SubLedgerLookupResult sl, ApiVoucherSupport.Owner owner, String workDate) {
        return session.getDocumentAdjustmentApiClient().fetchPendingDocuments(DocumentAdjustmentApiClient.MODULE_AR, sl.getGlCode(), sl.getSlCode(), owner.ouCode(), workDate);
    }

    /** Debit-side (customer invoices), non-zero pending, on {@code siteName} when one is given. */
    private static List<PendingDocument> eligible(List<PendingDocument> pending, String siteName) {
        return pending.stream()
                .filter(p -> p.getPending() != null && p.getPending().signum() != 0)
                .filter(p -> p.getDebit_Credit() == null || "D".equalsIgnoreCase(p.getDebit_Credit()))
                .filter(p -> siteName == null || siteName.equalsIgnoreCase(p.getRef_Admsite_Name()))
                .toList();
    }

    public static BigDecimal eligibleTotal(List<PendingDocument> pending, String siteName) {
        return eligible(pending, siteName).stream().map(p -> p.getPending().abs()).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Oldest-first allocation of {@code amount}; {@code null} when the eligible documents do not cover it. Pure, so unit-testable. */
    public static List<AllocationLine> allocate(List<PendingDocument> pending, BigDecimal amount, String siteName) {
        List<PendingDocument> ordered = new ArrayList<>(eligible(pending, siteName));
        ordered.sort(Comparator.comparing((PendingDocument p) -> dateOf(p.getDocument_Date()), Comparator.nullsLast(Comparator.naturalOrder()))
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

    private static List<ApVoucherAdjustmentDetail> adjustmentsOf(List<AllocationLine> lines) {
        List<ApVoucherAdjustmentDetail> out = new ArrayList<>();
        for (AllocationLine l : lines) {
            double adjusted = l.amount().doubleValue();
            out.add(adjustment(l.document(), adjusted));
        }
        return out;
    }

    /** Reduces the adjustments, last document first, until they total {@code target} (never below zero); a no-op when they already total no more. */
    public static void fitAdjustmentsTo(List<ApVoucherAdjustmentDetail> adjustments, BigDecimal target) {
        BigDecimal excess = BigDecimal.valueOf(adjustments.stream().mapToDouble(ApVoucherAdjustmentDetail::getAdjustedAmount).sum())
                .setScale(2, RoundingMode.HALF_UP).subtract(target);
        for (int i = adjustments.size() - 1; i >= 0 && excess.signum() > 0; i--) {
            ApVoucherAdjustmentDetail a = adjustments.get(i);
            BigDecimal current = BigDecimal.valueOf(a.getAdjustedAmount()).setScale(2, RoundingMode.HALF_UP);
            BigDecimal cut = excess.min(current);
            double now = current.subtract(cut).doubleValue();
            a.setAdjustedAmount(now);
            a.setInvoiceAdjustedAmountAfterDiscount(now);
            excess = excess.subtract(cut);
        }
    }

    private static List<ApVoucherAdjustmentDetail> adjustmentsFor(List<SelectDocument> wanted, List<PendingDocument> pending, SubLedgerLookupResult sl) {
        List<ApVoucherAdjustmentDetail> out = new ArrayList<>();
        for (SelectDocument sd : wanted) {
            PendingDocument pd = pending.stream().filter(p -> p.getDocument_No() != null && p.getDocument_No().equalsIgnoreCase(sd.getDocumentNumber()))
                    .findFirst().orElseThrow(() -> new SkipException("Skipped due to lack of data: document " + sd.getDocumentNumber()
                            + " is no longer pending for '" + sl.getSlName() + "' (" + pending.size() + " pending)."));
            out.add(adjustment(pd, sd.getAdjustmentAmount().doubleValue()));
        }
        return out;
    }

    private static ApVoucherAdjustmentDetail adjustment(PendingDocument d, double adjusted) {
        return ApVoucherAdjustmentDetail.builder()
                .docCode(Long.parseLong(d.getEntCode()))
                .documentType(d.getEntype())
                .actualAmount(d.getPending().abs().doubleValue())
                .adjustedAmount(adjusted)
                .invoiceAdjustedAmountAfterDiscount(adjusted)
                .build();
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

    /** The UI's dd/MM/yyyy instrument date as the API's work-date text; the work date itself when blank or unreadable. */
    static String instrumentDate(String uiDate, String fallbackWorkDate) {
        return GeneralVoucherApiRequestMapper.instrumentDate(uiDate, fallbackWorkDate);
    }

    private static LocalDate dateOf(String iso) {
        if (iso == null || iso.length() < 10) return null;
        try {
            return LocalDate.parse(iso.substring(0, 10));
        } catch (RuntimeException e) {
            return null;
        }
    }
}
