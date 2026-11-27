package com.gsl.api.integration;

import com.gsl.api.client.DocSchemeSelector;
import com.gsl.api.client.GeneralVoucherApiClient;
import com.gsl.api.core.ApiSessionBundle;
import com.gsl.api.model.common.CashBankLedgerLookupResult;
import com.gsl.api.model.common.DocNumberSchemeEntry;
import com.gsl.api.model.common.SubLedgerLookupResult;
import com.gsl.api.model.udf.UdfValueEntry;
import com.gsl.api.model.generalvoucher.CostCenterAllocation;
import com.gsl.api.model.generalvoucher.CostCenterSiteLookupResult;
import com.gsl.api.model.generalvoucher.GeneralVoucherCreateRequest;
import com.gsl.api.model.generalvoucher.GeneralVoucherDetailLine;
import com.gsl.api.model.generalvoucher.GeneralVoucherDocSchemeRef;
import com.gsl.api.model.generalvoucher.GeneralVoucherOwnerSite;
import com.gsl.api.model.generalvoucher.GlLedgerLookupResult;
import com.gsl.enums.CashBankType;
import com.gsl.enums.PaymentSelectionType;
import com.gsl.enums.VoucherDomain;
import com.gsl.testdata.Finance.Operations.Vouchers.GeneralVoucher.DocumentInformation;
import com.gsl.testdata.Finance.Operations.Vouchers.GeneralVoucher.ExpenseIncomeDetail;
import com.gsl.testdata.Finance.Operations.Vouchers.GeneralVoucher.PaymentInformation;
import com.gsl.testdata.Finance.Operations.Vouchers.GeneralVoucher.SiteAllocation;
import com.gsl.testdata.dto.MergedFinanceGeneralVoucherData;
import com.gsl.utils.dataprovider.fixture.finance.GeneralVoucherPaymentVariant;
import com.gsl.utils.dataprovider.fixture.finance.GeneralVoucherScenarioType;
import com.gsl.utils.dataprovider.source.finance.ApiVoucherSupport;
import org.testng.SkipException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Turns a General Voucher test-data object (names only, chosen by the data source) into a WebAPI create request: the General Voucher twin of
 * {@link ApVoucherApiRequestMapper}. Every name in the data object is looked up again through the API as the API user sees it (owner site, Cash/Bank
 * ledger, doc scheme, each line's General Ledger, sub-ledger and allocated sites) and the codes of what was found go into the request. Anything the
 * API user is not offered skips the scenario with the reason, never silently swapped.
 *
 * <p>Supported: the Create matrix ({@link GeneralVoucherScenarioType#POSITIVE_COMBINATION}) and mixed types ({@link GeneralVoucherScenarioType#MIXED_TYPES}),
 * with Cash/Bank/Cheque/NEFT payment per row, reversal, narration and site splits.
 */
public final class GeneralVoucherApiRequestMapper {

    private static final DateTimeFormatter UI_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private GeneralVoucherApiRequestMapper() {}

    /** What was resolved: the request, the header as the API will hold it (the test-data header is aligned to it), and the decisions taken. */
    public record Mapped(GeneralVoucherCreateRequest request, DocumentInformation alignedDocument, ApiVoucherSupport.Owner owner, List<String> log) {}

    /** Skips with a reason for a data object this mapper does not build. */
    static void requireSupported(MergedFinanceGeneralVoucherData data) {
        GeneralVoucherScenarioType t = data.getScenarioType();
        if (t != GeneralVoucherScenarioType.POSITIVE_COMBINATION && t != GeneralVoucherScenarioType.MIXED_TYPES) {
            throw new SkipException("Skipped - the General Voucher API mapper does not build scenario " + t + " yet.");
        }
        if (data.getDocumentInformation() == null || data.getExpenseIncomeDetailList() == null || data.getExpenseIncomeDetailList().isEmpty()) {
            throw new SkipException("Skipped - the General Voucher test data is not loaded (no document header or no expense/income rows).");
        }
    }

    public static Mapped map(MergedFinanceGeneralVoucherData data, ApiSessionBundle session) {
        requireSupported(data);
        List<String> log = new ArrayList<>();
        GeneralVoucherApiClient gv = session.getGeneralVoucherApiClient();
        long emp = Long.parseLong(session.getUserId());
        DocumentInformation doc = data.getDocumentInformation();

        // ── Owner site + header Cash/Bank ledger: the first site (of the API user) that offers the data object's ledger by name ──
        CashBankType first = headerType(data);
        CashBankLedgerLookupResult header = null;
        ApiVoucherSupport.Owner owner = null;
        for (CashBankType type : new CashBankType[]{first, first == CashBankType.BANK ? CashBankType.CASH : CashBankType.BANK}) {
            ApiVoucherSupport.OwnerResolution r;
            try {
                r = ApiVoucherSupport.resolveOwner(gv, emp, type);
            } catch (SkipException noSiteOfThisKind) {
                continue;
            }
            for (CashBankLedgerLookupResult l : r.choice().ledgers()) {
                if (doc.getCashbank() == null || doc.getCashbank().isBlank() || doc.getCashbank().trim().equalsIgnoreCase(l.getGlName() == null ? null : l.getGlName().trim())) {
                    header = l;
                    owner = r.owner();
                    break;
                }
            }
            if (header != null) break;
        }
        if (header == null) {
            throw new SkipException("Skipped due to lack of data: Cash/Bank ledger '" + doc.getCashbank() + "' chosen for this voucher is not offered to the API user.");
        }
        UserSite siteInfo = UserSite.of(gv, owner);
        log.add(ApiVoucherSupport.ownerLine(owner));
        log.add("  Cash/Bank GL='" + header.getGlName() + "' (glcode=" + header.getGlCode() + ", " + ("C".equalsIgnoreCase(header.getSourceType()) ? "Cash" : "Bank") + ")");
        boolean cash = "C".equalsIgnoreCase(header.getSourceType());

        LocalDate date = doc.getDocumentdate() != null ? doc.getDocumentdate() : LocalDate.now();
        String workDate = GeneralVoucherApiClient.workDate(date);

        // ── Doc scheme by the name the data source chose (it is the scheme with numbers left) ──
        List<DocNumberSchemeEntry> schemes = gv.fetchDocNumberSchemes(owner.siteCode(), workDate);
        DocNumberSchemeEntry scheme;
        try {
            scheme = DocSchemeSelector.select(schemes, doc.getVoucherno(), "General Voucher", "General Voucher");
        } catch (RuntimeException notOffered) {
            throw new SkipException("Skipped due to lack of data: doc scheme '" + doc.getVoucherno() + "' is not offered to the API user (" + notOffered.getMessage() + ").");
        }
        if (scheme == null) throw new SkipException("Skipped due to lack of data: no General Voucher doc scheme is offered to the API user.");
        log.add("  Doc scheme='" + scheme.getName() + "' (code=" + scheme.getCode() + ")");

        // ── Lines ──
        List<GlLedgerLookupResult> ledgers = gv.fetchLedgers(owner.siteCode(), emp, owner.ouCode(), workDate);
        List<GeneralVoucherDetailLine> lines = new ArrayList<>();
        for (ExpenseIncomeDetail row : data.getExpenseIncomeDetailList()) {
            lines.add(line(data, row, ledgers, gv, owner, workDate, cash, log));
        }

        List<UdfValueEntry> udf = gv.fetchAndBuildUdfValues();
        gv.validateVoucherDate(emp, workDate, owner.ouCode(), 0);
        GeneralVoucherCreateRequest request = GeneralVoucherCreateRequest.builder()
                .empCode(emp).connectedOUCode(owner.ouCode())
                .ownerSite(GeneralVoucherOwnerSite.builder().code(owner.siteCode()).name(siteInfo.name).siteType(siteInfo.siteType)
                        .shortName(siteInfo.shortName).ouName(siteInfo.ouName).ouCode(owner.ouCode()).build())
                .docScheme(GeneralVoucherDocSchemeRef.builder().code(scheme.getCode()).build())
                .cashBankLedger(header)
                .voucherDate(workDate)
                .reference(doc.getReference())
                .remarks(doc.getRemarks())
                .expenseIncomeDetail(lines)
                .markedForSaveAndRelease(false)
                .requestId(String.valueOf(System.nanoTime()))
                .udfDetails(udf).udfValues(udf)
                .build();

        DocumentInformation aligned = new DocumentInformation(doc.getTestCaseId(), scheme.getName(), date, doc.getReference(), header.getGlName(), doc.getRemarks());
        aligned.setOwnersite(owner.siteName());
        return new Mapped(request, aligned, owner, log);
    }

    /** The header ledger kind the data source meant: the payment variant of its fixture options, Bank unless Cash. */
    private static CashBankType headerType(MergedFinanceGeneralVoucherData data) {
        GeneralVoucherPaymentVariant v = data.getFixtureOptions() == null ? null : data.getFixtureOptions().getPaymentVariant();
        return v == null ? CashBankType.BANK : v.cashBankType();
    }

    private static GeneralVoucherDetailLine line(MergedFinanceGeneralVoucherData data, ExpenseIncomeDetail row, List<GlLedgerLookupResult> ledgers,
                                                 GeneralVoucherApiClient gv, ApiVoucherSupport.Owner o, String workDate, boolean cash, List<String> log) {
        String lineNo = row.getLineNo();
        GlLedgerLookupResult gl = ledgers.stream()
                .filter(l -> "G".equalsIgnoreCase(l.getSourceType()) && l.getGlName() != null && l.getGlName().trim().equalsIgnoreCase(trim(row.getGeneralLedger())))
                .findFirst()
                .orElseThrow(() -> new SkipException("Skipped due to lack of data: General Ledger '" + row.getGeneralLedger() + "' (row " + lineNo
                        + ") is not offered to the API user at site '" + o.siteName() + "'."));

        SubLedgerLookupResult sl = null;
        if (gl.isSubLedgerApplicable()) {
            List<SubLedgerLookupResult> sls = gv.fetchSubLedgers(gl.getGlCode(), o.siteCode(), o.empCode(), o.ouCode(), workDate);
            sl = sls == null ? null : sls.stream()
                    .filter(s -> s.getSlName() != null && s.getSlName().trim().equalsIgnoreCase(trim(row.getSubLedger())))
                    .findFirst()
                    .or(() -> sls.stream().filter(s -> s.getSlid() != null && s.getSlid().equalsIgnoreCase(row.getSubLedgerId())).findFirst())
                    .orElse(null);
            if (sl == null) {
                throw new SkipException("Skipped due to lack of data: sub-ledger '" + row.getSubLedger() + "' (row " + lineNo + ", GL '" + gl.getGlName()
                        + "') is not offered to the API user.");
            }
        }

        BigDecimal amount = row.isDebit() ? row.getExpenseDr() : row.getIncomeCr();
        double amt = amount == null ? 0 : amount.doubleValue();

        List<CostCenterAllocation> allocations = null;
        if (gl.isSiteApplicable()) {
            List<SiteAllocation> wanted = data.getSiteAllocationsForLine(lineNo);
            if (wanted.isEmpty()) {
                throw new SkipException("Skipped - row " + lineNo + " is on a site-applicable ledger but the data object allocates no site.");
            }
            List<CostCenterSiteLookupResult> offered = gv.fetchCostCenterSites(gl.getGlCode(), sl == null ? null : sl.getSlCode(), o.ouCode(),
                    o.siteCode(), o.empCode(), workDate, Math.max(wanted.size(), 1));
            allocations = new ArrayList<>();
            for (SiteAllocation sa : wanted) {
                CostCenterSiteLookupResult s = offered == null ? null : offered.stream()
                        .filter(x -> x.getName() != null && x.getName().trim().equalsIgnoreCase(trim(sa.getSiteName()))).findFirst().orElse(null);
                if (s == null) {
                    throw new SkipException("Skipped due to lack of data: site '" + sa.getSiteName() + "' (row " + lineNo + ") is not offered for allocation to the API user.");
                }
                allocations.add(s.toAllocation(sa.getAmount() == null ? amt : sa.getAmount().doubleValue(), o.ouCode()));
            }
        }

        GeneralVoucherDetailLine.GeneralVoucherDetailLineBuilder b = GeneralVoucherDetailLine.builder()
                .glCode(gl.getGlCode()).glName(gl.getGlName()).groupName(gl.getGroupName())
                .siteApplicable(allocations == null ? "N" : "Y")
                .slCode(sl == null ? null : sl.getSlCode()).slName(sl == null ? "" : sl.getSlName())
                .expense(row.isDebit() ? amt : 0).income(row.isDebit() ? 0 : amt)
                .isReversal(row.isReversalYes() ? "Y" : "N")
                .ledgerNarration(row.getLedgerNarration() == null ? "" : row.getLedgerNarration())
                .costCenterAllocations(allocations)
                .paymentMode(cash ? "H" : "C");

        PaymentInformation p = data.paymentForLine(lineNo);
        if (p != null && !cash && p.getPaymentMode() != null) {
            b.paymentMode(p.getPaymentMode().dbCode());
            if (p.getPaymentMode() == PaymentSelectionType.CHEQUE || p.getPaymentMode() == PaymentSelectionType.NEFT_RTGS) {
                b.instrumentNumber(p.getInstrumentNo());
                b.instrumentDate(instrumentDate(p.getInstrumentDate(), workDate));
                if (p.getDrawnOn() != null && !p.getDrawnOn().isBlank()) b.drawnOn(p.getDrawnOn());
                if (p.getReference() != null && !p.getReference().isBlank()) b.paymentReference(p.getReference());
            }
        }
        log.add("  Row " + lineNo + ": GL '" + gl.getGlName() + "' " + (row.isDebit() ? "Dr " : "Cr ") + amt
                + (sl != null ? ", sub-ledger '" + sl.getSlName() + "'" : "")
                + (allocations != null ? ", " + allocations.size() + " site(s)" : "")
                + (p != null && p.getPaymentMode() != null ? ", payment " + p.getPaymentMode().label() : ""));
        return b.build();
    }

    /** The UI's dd/MM/yyyy instrument date as the API's work-date text; the work date itself when blank or unreadable. */
    public static String instrumentDate(String uiDate, String fallbackWorkDate) {
        if (uiDate == null || uiDate.isBlank()) return fallbackWorkDate;
        try {
            return GeneralVoucherApiClient.workDate(LocalDate.parse(uiDate.trim(), UI_DATE));
        } catch (RuntimeException e) {
            return fallbackWorkDate;
        }
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    /** The owner site's descriptive fields the request wants (type, short name, OU name), read from the user's site context. */
    private static final class UserSite {
        String name;
        String siteType;
        String shortName;
        String ouName;

        static UserSite of(GeneralVoucherApiClient gv, ApiVoucherSupport.Owner owner) {
            UserSite u = new UserSite();
            u.name = owner.siteName();
            com.gsl.api.model.common.UserSiteContext ctx = gv.fetchUserContext();
            for (com.gsl.api.model.common.UserSiteContext.Site s : ctx.getSites()) {
                if (s.getSiteCode() == owner.siteCode()) {
                    u.name = s.getSiteName();
                    u.siteType = s.getSiteType();
                    u.shortName = s.getShortName();
                    u.ouName = s.getOuName();
                    break;
                }
            }
            return u;
        }
    }
}
