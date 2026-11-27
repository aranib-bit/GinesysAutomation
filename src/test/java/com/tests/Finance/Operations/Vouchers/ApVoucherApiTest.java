package com.tests.Finance.Operations.Vouchers;

import com.gsl.annotations.FrameworkAnnotation;
import com.gsl.annotations.TestCaseId;
import com.gsl.api.client.ApVoucherApiClient;
import com.gsl.api.core.ApiSessionBundle;
import com.gsl.api.integration.ApVoucherApiRequestMapper;
import com.gsl.api.validator.ApiAssert;
import com.gsl.api.validator.ApiResult;
import com.gsl.database.DocumentReservationRegistry;
import com.gsl.database.ReferenceSiteAmountRegistry;
import com.gsl.driver.DriverManager;
import com.gsl.enums.ApiPlatform;
import com.gsl.enums.AppOperation;
import com.gsl.enums.TestAuthor;
import com.gsl.enums.TestScope;
import com.gsl.enums.TestType;
import com.gsl.flow.Finance.Operations.Common.VoucherSaveCtx;
import com.gsl.flow.Finance.Operations.Common.VoucherSaveFlowSteps;
import com.gsl.pages.enums.topmenucomponent.MainModuleType;
import com.gsl.reports.ActualResultsHolder;
import com.gsl.reports.ApVoucherExtentDescriptionLogger;
import com.gsl.reports.ApiValidationReporter;
import com.gsl.reports.DbGatheringExtentLogger;
import com.gsl.reports.ReportLogger;
import com.gsl.reports.StepExecutor;
import com.gsl.testdata.UserCredential;
import com.gsl.testdata.Finance.Operations.Vouchers.APVoucher.SubLedgerInformation;
import com.gsl.testdata.dto.MergedFinanceApVoucherData;
import com.gsl.utils.dataprovider.MergedFinApVoucherDataSupplier;
import com.gsl.utils.dataprovider.fixture.finance.ApVoucherScenarioType;
import com.gsl.utils.dataprovider.source.finance.ApVoucherLazyLoader;
import com.gsl.utils.dataprovider.source.finance.PendingDocumentRecheck;
import com.gsl.validation.api.ApiCheckRow;
import com.gsl.validation.db.finance.APVoucherDbValidator;
import com.gsl.validation.db.finance.VoucherDbContextBuilder;
import com.tests.WebApiTest;
import io.restassured.response.Response;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AP Voucher through WEBAPI: run mode = API (no browser). Each test executes the SAME test-data object the matching UI test in
 * {@code CreateApVoucher} fills the form from: the data source ({@code testdata.source}) builds it, and the test only differs in how it is
 * executed (a request is posted instead of a form filled). The result is validated and reported exactly like the UI test: Test Data
 * Resolution, SQL Queries Executed, Database Validation (the four-level {@link APVoucherDbValidator}), Finalize save assertions, Test Result
 * and Actual Results.
 *
 * <p>Scenarios: advance without TDS, advance with TDS (gross = TDS), document payment by Select Document. The mapping lives in
 * {@link ApVoucherApiRequestMapper}; a scenario shape it does not build yet skips with the reason.
 *
 * <p>Runs only when asked for: {@code -Dexec.speed=FAST} or {@code -Dfw.type=API} (see {@code TestSelectionEngine#isUnrequestedApi}), so
 * existing suites are unchanged.
 */
public class ApVoucherApiTest extends WebApiTest {

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceAPVoucher",
            operation = AppOperation.ADD, scopes = TestScope.MANDATORY, type = TestType.API, platform = ApiPlatform.WEBAPI)
    @TestCaseId("FIN-AP-API-ADD-ADV-NOTDS")
    @Test(description = "Create AP Voucher - Advance Payment (no TDS) through WebAPI",
            dataProvider = "FinanceApVoucherData", dataProviderClass = MergedFinApVoucherDataSupplier.class)
    public void createApVoucherAdvanceNoTdsViaApi(UserCredential user, MergedFinanceApVoucherData placeholder) {
        run(placeholder, "createApVoucherAdvanceNoTdsViaApi");
    }

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceAPVoucher",
            operation = AppOperation.ADD, scopes = TestScope.MANDATORY, type = TestType.API, platform = ApiPlatform.WEBAPI)
    @TestCaseId("FIN-AP-API-ADD-ADV-TDS")
    @Test(description = "Create AP Voucher - Advance Payment with TDS (gross = TDS) through WebAPI",
            dataProvider = "FinanceApVoucherData", dataProviderClass = MergedFinApVoucherDataSupplier.class)
    public void createApVoucherAdvanceTdsViaApi(UserCredential user, MergedFinanceApVoucherData placeholder) {
        run(placeholder, "createApVoucherAdvanceTdsViaApi");
    }

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceAPVoucher",
            operation = AppOperation.ADD, scopes = TestScope.MANDATORY, type = TestType.API, platform = ApiPlatform.WEBAPI)
    @TestCaseId("FIN-AP-API-ADD-DOC-SEL")
    @Test(description = "Create AP Voucher - Document Payment by Select Document through WebAPI",
            dataProvider = "FinanceApVoucherData", dataProviderClass = MergedFinApVoucherDataSupplier.class)
    public void createApVoucherSelectDocumentViaApi(UserCredential user, MergedFinanceApVoucherData placeholder) {
        run(placeholder, "createApVoucherSelectDocumentViaApi");
    }

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceAPVoucher",
            operation = AppOperation.ADD, scopes = TestScope.MANDATORY, type = TestType.API, platform = ApiPlatform.WEBAPI)
    @TestCaseId("FIN-AP-API-ADD-DOC-FIFO")
    @Test(description = "Create AP Voucher - Document Payment by FIFO Set-Off through WebAPI",
            dataProvider = "FinanceApVoucherData", dataProviderClass = MergedFinApVoucherDataSupplier.class)
    public void createApVoucherFifoViaApi(UserCredential user, MergedFinanceApVoucherData placeholder) {
        run(placeholder, "createApVoucherFifoViaApi");
    }

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceAPVoucher",
            operation = AppOperation.ADD, scopes = TestScope.MANDATORY, type = TestType.API, platform = ApiPlatform.WEBAPI)
    @TestCaseId("FIN-AP-API-ADD-DOC-REFFIFO")
    @Test(description = "Create AP Voucher - Document Payment by Reference Sitewise FIFO Set-Off through WebAPI",
            dataProvider = "FinanceApVoucherData", dataProviderClass = MergedFinApVoucherDataSupplier.class)
    public void createApVoucherRefSitewiseFifoViaApi(UserCredential user, MergedFinanceApVoucherData placeholder) {
        run(placeholder, "createApVoucherRefSitewiseFifoViaApi");
    }

    /**
     * The API twin of {@code createApVoucherNegativeBoundary}. Per scenario: a positive boundary (smallest valid amount, blank Reference) is created and
     * validated like any advance; a scenario the server should REFUSE is posted spoiled and must not create a voucher; a scenario that only exists in the
     * browser (Add Row popup, read-only cell, form recovery) skips with that reason. REGRESSION scope: run with {@code -Dfw.scope=REGRESSION -Dapv.group=REGRESSION_PHASE1}.
     */
    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceAPVoucher",
            operation = AppOperation.ADD, scopes = TestScope.REGRESSION, type = TestType.API, platform = ApiPlatform.WEBAPI)
    @TestCaseId("FIN-AP-API-ADD-NEG")
    @Test(description = "Create AP Voucher - Negative and Boundary through WebAPI",
            dataProvider = "FinanceApVoucherData", dataProviderClass = MergedFinApVoucherDataSupplier.class)
    public void createApVoucherNegativeBoundaryViaApi(UserCredential user, MergedFinanceApVoucherData placeholder) {
        run(placeholder, "createApVoucherNegativeBoundaryViaApi");
    }

    /** The flow shared by every scenario above. */
    private void run(MergedFinanceApVoucherData placeholder, String methodName) {
        try {
            execute(load(placeholder, methodName));
        } finally {
            // The data source reserves the pending documents it picked for this thread. A UI test releases them in its own teardown; an API
            // test has none, so without this they stay reserved for the rest of the JVM and starve later tests.
            DocumentReservationRegistry.releaseCurrentThread();
            ReferenceSiteAmountRegistry.releaseCurrentThread();
            com.gsl.database.reservation.DataClaims.releaseCurrentThread();
            com.gsl.api.validator.schema.SchemaValidationLog.end();
        }
    }

    /** Why a scenario of the negative/boundary twin has no API check, or null when it has one. */
    private static String notApplicableReason(ApVoucherScenarioType s) {
        if (s == null) return null;
        return switch (s) {
            case NEG_BLANK_CASHBANK_ADD_ROW, NEG_BLANK_CASHBANK_ADD_ROW_RECOVER ->
                    "Skipped - client-side only: the Add Row popup and the form recovery after it have no server-side counterpart.";
            case NEG_BLANK_SUBLEDGER_RECOVER -> "Skipped - the recovery after a blank sub-ledger is a form behaviour; the refusal itself is covered by NEG_BLANK_SUBLEDGER.";
            case DOC_AMOUNT_READ_ONLY -> "Skipped - client-side only: the read-only Amount cell dialog has no server-side counterpart.";
            case NEG_EXTINCT_VENDOR_NOT_OFFERED -> "Skipped - not built yet: needs the extinct vendor picked from the DB and the lookup asserted to omit it.";
            case NEG_DOC_SCHEME_EXHAUSTED -> "Skipped - not built yet: needs an exhausted scheme provisioned (DB mode) and the voucher counter checked before and after.";
            default -> null;
        };
    }

    private void execute(MergedFinanceApVoucherData data) {
        String notApplicable = notApplicableReason(data.getScenarioType());
        if (notApplicable != null) {
            DbGatheringExtentLogger.log(data);
            throw new SkipException(notApplicable);
        }
        if (ApVoucherApiRequestMapper.isRefusalScenario(data.getScenarioType())) {
            executeRefusal(data);
            return;
        }
        // Same report nodes, same order as the UI test.
        DbGatheringExtentLogger.log(data);
        ApVoucherExtentDescriptionLogger.log(data);
        ActualResultsHolder.get().setVoucherType("AP");
        ActualResultsHolder.get().setTestData(data);
        ActualResultsHolder.get().setApiRun(true);

        // Schema validation of every API call this test makes (request and response); rendered and enforced after the save is verified.
        // Not for refusal scenarios (their payload is spoiled on purpose) - those never reach this method.
        if (com.gsl.validation.ValidationSwitches.run(com.gsl.validation.ValidationSwitches.Area.API)) {
            com.gsl.api.validator.schema.SchemaValidationLog.begin();
        }
        final ApiSessionBundle[] session = new ApiSessionBundle[1];
        StepExecutor.step("Login via WebAPI", () -> session[0] = session());
        ApVoucherApiClient ap = session[0].getApVoucherApiClient();

        final ApVoucherApiRequestMapper.Mapped[] mapped = new ApVoucherApiRequestMapper.Mapped[1];
        StepExecutor.step("Resolve references via API", () -> {
            mapped[0] = ApVoucherApiRequestMapper.map(data, session[0]);
            com.gsl.reports.DataFlowLog.render();   // inside this step, so the table sits with the calls it explains
            // The documents the data source reserved must still be pending now; the UI flow re-checks them right after the header fill.
            if (!data.isOnAccount()) PendingDocumentRecheck.verifyCurrentThread();
        });
        ApVoucherApiRequestMapper.Mapped m = mapped[0];
        m.log().forEach(ReportLogger::api);
        com.gsl.reports.ReservedDataReporter.render();
        align(data, m);

        VoucherSaveCtx ctx = new VoucherSaveCtx();
        // Document payments: the finpost of the documents to be adjusted before and after the save, as the UI flow captures it.
        if (!data.isOnAccount()) {
            StepExecutor.step("Capture Pre-Save DB State (finpost snapshot)", () -> VoucherDbContextBuilder.capturePreState(data));
        }
        final ApiResult[] result = new ApiResult[1];
        StepExecutor.step("Create AP Voucher via API", () -> {
            VoucherDbContextBuilder.markSaveStart();   // just before the save, as the UI flow does, so the creation_dt check is meaningful
            Response raw = ap.createApVoucherExpectFailure(m.request());   // never throws on a refusal: the status is asserted, not an exception
            result[0] = ApiResult.from(raw);
        });

        ApiAssert api = ApiAssert.on("Response")
                .statusIn(result[0], 200, 201)
                .jsonEquals(result[0], "success", true)
                .jsonNotBlank(result[0], "result.docScheme")
                .jsonNotBlank(result[0], "result.code");
        String docNo = result[0].jsonString("result.docScheme");
        String code = result[0].jsonString("result.code");
        List<ApiCheckRow> rows = new ArrayList<>(api.rows());

        StepExecutor.step("Verify Save Result (API)", () -> {
            if (api.allPassed() && code != null && code.matches("\\d+")) {
                ctx.docNo = docNo;
                ReportLogger.api("[AP API] created {} (vchcode={}) in {} ms", docNo, code, result[0].durationMs());
                com.gsl.reports.DataFlowLog.start();
                com.gsl.reports.DataFlowLog.record("Voucher number", docNo, "POST Finance/api/vouchers/ap response · result.docScheme", "reported as the created document; DB validation key");
                com.gsl.reports.DataFlowLog.record("Voucher code (vchcode)", code, "POST Finance/api/vouchers/ap response · result.code",
                        "rootview read-back (status + header fields); DB validation lookup");
                String status = ap.fetchDocumentStatus(Long.parseLong(code), m.owner().ouCode(), m.owner().empCode());
                // Posted (P) or Unposted (U) when the voucher went for approval; anything else means it is not readable back.
                rows.addAll(ApiAssert.on("Response").that("rootview status", "P or U", String.valueOf(status),
                        "P".equals(status) || "U".equals(status)).rows());
                readBack(ap, Long.parseLong(code), m);
                com.gsl.reports.DataFlowLog.render();
            }
            Map<String, String> titles = new LinkedHashMap<>();
            titles.put("Response", "API response and read-back");
            ApiValidationReporter.report(rows, titles,
                    "POST Finance/api/vouchers/ap (" + result[0].status() + ", " + result[0].durationMs() + " ms)");
            rows.stream().filter(r -> !r.passed()).forEach(r -> ctx.softAssert.fail(
                    r.group() + " / " + r.check() + ": expected " + r.expected() + ", got " + r.actual()));
        });

        if (com.gsl.api.validator.schema.SchemaValidationLog.isActive()) {
            StepExecutor.step("Schema Validation (API)", () -> {
                Map<String, String> context = new LinkedHashMap<>();
                context.put("Scenario", String.valueOf(data.getScenarioType()));
                context.put("On Account (advance)", data.isOnAccount() ? "YES" : "NO");
                context.put("TDS provided", data.isTdsProvided() ? "YES" : "NO");
                context.put("Ledger applicability flags", "sub-ledger / site applicability are not returned by the AP lookups (null), so no applicability-dependent rule applies to this voucher type");
                com.gsl.reports.SchemaValidationReporter.render(context);
                com.gsl.api.validator.schema.SchemaValidationLog.blockingFailures().forEach(ctx.softAssert::fail);
            });
            com.gsl.api.validator.schema.SchemaValidationLog.end();
        }

        if (!data.isOnAccount() && ctx.docNo != null) {
            StepExecutor.step("Capture Post-Save DB State (finpost snapshot)", VoucherDbContextBuilder::capturePostState);
        }

        // The same four-level database validation as the UI test. Only possible once a voucher number exists.
        if (ctx.docNo != null) {
            VoucherSaveFlowSteps.databaseValidation(ctx, no ->
                    new APVoucherDbValidator().validate(VoucherDbContextBuilder.buildAp(no, data)));
        }
        VoucherSaveFlowSteps.finalizeAsserts(ctx);
    }

    /**
     * What the API accepted can differ from what the data source picked at random, so the data object is aligned to what was SENT; the
     * validation then proves the database holds exactly that.
     */
    /**
     * The scenario's request is spoiled on purpose and posted: the server must refuse it and must not create a voucher. No database validation follows,
     * because there is nothing to validate; the status and the server's own message are recorded in the API Validation table, so the exact wording can be
     * pinned later from a real run instead of guessed.
     */
    private void executeRefusal(MergedFinanceApVoucherData data) {
        DbGatheringExtentLogger.log(data);
        ApVoucherExtentDescriptionLogger.log(data);
        ActualResultsHolder.get().setVoucherType("AP");
        ActualResultsHolder.get().setTestData(data);
        ActualResultsHolder.get().setApiRun(true);
        ActualResultsHolder.get().setUiOwnerSite("n/a - request refused");
        ActualResultsHolder.get().setUiCashBank("n/a - request refused");
        ActualResultsHolder.get().setUiOnAccount("n/a - request refused");

        // Refusal scenario: the refused call's request is shown against the request schema with its differences as EXPECTED, and its response
        // must match the refusal-envelope schema; every other call (lookups) is validated normally.
        if (com.gsl.validation.ValidationSwitches.run(com.gsl.validation.ValidationSwitches.Area.API)) {
            com.gsl.api.validator.schema.SchemaValidationLog.begin(true);
        }
        final ApiSessionBundle[] session = new ApiSessionBundle[1];
        StepExecutor.step("Login via WebAPI", () -> session[0] = session());
        ApVoucherApiClient ap = session[0].getApVoucherApiClient();

        final ApVoucherApiRequestMapper.Mapped[] mapped = new ApVoucherApiRequestMapper.Mapped[1];
        StepExecutor.step("Resolve references via API", () -> mapped[0] = ApVoucherApiRequestMapper.negative(data, session[0]));
        mapped[0].log().forEach(ReportLogger::api);

        VoucherSaveCtx ctx = new VoucherSaveCtx();
        final ApiResult[] result = new ApiResult[1];
        StepExecutor.step("Post invalid AP Voucher via API", () -> result[0] = ApiResult.from(ap.createApVoucherExpectFailure(mapped[0].request())));

        ApiResult r = result[0];
        String code = r.jsonString("result.code");
        boolean refused = r.status() >= 400 || "false".equalsIgnoreCase(r.jsonString("success"));
        boolean created = !refused && code != null && code.matches("\\d+");
        String flatBody = r.body() == null ? "" : r.body().replaceAll("\\s+", " ").trim();
        ApiAssert api = ApiAssert.on("Response")
                .that("server refuses the request", "HTTP >= 400 or success=false",
                        "HTTP " + r.status() + ", success=" + r.jsonString("success") + (flatBody.isEmpty() ? "" : " [body: " + (flatBody.length() > 400 ? flatBody.substring(0, 400) + "..." : flatBody) + "]"),
                        refused)
                .that("no voucher created", "no voucher code", code == null ? "none" : code, !created);
        StepExecutor.step("Verify refusal (API)", () -> {
            Map<String, String> titles = new LinkedHashMap<>();
            titles.put("Response", "API response (a refusal is expected)");
            ApiValidationReporter.report(new ArrayList<>(api.rows()), titles, "POST Finance/api/vouchers/ap (" + r.status() + ", " + r.durationMs() + " ms)");
            if (created) {
                ReportLogger.warn("[AP API] the server ACCEPTED the invalid request and created voucher " + r.jsonString("result.docScheme")
                        + " (vchcode=" + code + "): this scenario's check exists only in the browser.");
            }
            api.rows().stream().filter(row -> !row.passed()).forEach(row -> ctx.softAssert.fail(
                    row.group() + " / " + row.check() + ": expected " + row.expected() + ", got " + row.actual()));
        });
        if (com.gsl.api.validator.schema.SchemaValidationLog.isActive()) {
            StepExecutor.step("Schema Validation (API)", () -> {
                Map<String, String> context = new LinkedHashMap<>();
                context.put("Scenario", String.valueOf(data.getScenarioType()));
                context.put("Request", "spoiled on purpose - differences from the request schema are shown as EXPECTED, they are what the scenario changed");
                context.put("Server answer", "HTTP " + r.status() + ", success=" + r.jsonString("success") + (refused ? " (refused, as required)" : " (NOT refused)"));
                com.gsl.reports.SchemaValidationReporter.render(context);
                com.gsl.api.validator.schema.SchemaValidationLog.blockingFailures().forEach(ctx.softAssert::fail);
            });
            com.gsl.api.validator.schema.SchemaValidationLog.end();
        }
        VoucherSaveFlowSteps.finalizeAsserts(ctx);
    }

    private static void align(MergedFinanceApVoucherData data, ApVoucherApiRequestMapper.Mapped m) {
        data.setDocumentInformation(m.alignedDocument());
        if (m.rowAmount() != null) {
            // FIFO: the data object holds the amount the DB source computed; what was really sent is what the allocation could cover.
            SubLedgerInformation old = data.getSubLedgerInformationList().get(0);
            data.setSubLedgerInformationList(List.of(new SubLedgerInformation(old.getTestCaseID(), old.getLineNo(), old.getSubLedger(), old.getId(),
                    old.getGeneralLedger(), old.getReferenceSite(), old.getLedgerNarration(), old.getIsReversal(), old.getDeductTds(),
                    m.rowAmount(), old.getAdjustmentType(), old.getPaymentSelection())));
        }
        if (m.selectDocuments() != null) {
            // FIFO and Reference-wise FIFO have no documents in the data object; set what was adjusted so the tag validation checks it.
            data.setSelectDocumentList(m.selectDocuments());
        }
        data.getSubLedgerInformationList().get(0).setReferenceSite(m.referenceSite());
        if (m.clearPaymentInfo()) {
            data.setPaymentInformationList(List.of());   // a Bank request carries no cheque/NEFT instrument; the validator then expects the plain Bank mode
        }
        if (m.netPayable() != null) {
            // The database stores the NET payable as the line amount; the UI fills these two maps from the TDS popup, the API path from the request.
            String lineNo = data.getSubLedgerInformationList().get(0).getLineNo();
            data.getCapturedNetPayables().put(lineNo, m.netPayable());
            data.getCapturedTdsAmounts().put(lineNo, m.tdsAmount());
        }
    }

    private static final String NOT_IN_ROOTVIEW = "n/a (not in rootview header)";

    /**
     * An API run has no screen, so the "Actual" columns that a UI run reads from the form are filled from a READ-BACK of the saved voucher
     * (the rootview header). The header keys are logged so the mapping can be confirmed from a real run; a value the header does not carry is
     * reported as such rather than guessed from the request.
     */
    private static void readBack(ApVoucherApiClient ap, long vchcode, ApVoucherApiRequestMapper.Mapped m) {
        Map<String, Object> header = ap.fetchVoucherHeader(vchcode, m.owner().ouCode(), m.owner().empCode());
        StringBuilder keys = new StringBuilder();
        header.forEach((k, v) -> keys.append(k).append('=')
                .append(v == null ? "null" : String.valueOf(v).length() > 60 ? String.valueOf(v).substring(0, 60) + "..." : v).append("; "));
        ReportLogger.api("[AP API] rootview header fields: {}", keys);
        ActualResultsHolder h = ActualResultsHolder.get();
        // Keys confirmed from a live rootview (clone-staging, 2026-11-13): ownerSiteName, cashBankName, onAccount (boolean).
        h.setUiOwnerSite(headerText(header, "ownerSiteName", "ouName"));
        h.setUiCashBank(headerText(header, "cashBankName"));
        String onAccount = headerText(header, "onAccount");
        h.setUiOnAccount("true".equalsIgnoreCase(onAccount) ? "Yes" : "false".equalsIgnoreCase(onAccount) ? "No" : onAccount);
    }

    /** The first header entry among the candidate keys (exact, then case-insensitive), as text; the not-in-rootview marker when none matches. */
    private static String headerText(Map<String, Object> header, String... candidates) {
        for (String c : candidates) {
            for (Map.Entry<String, Object> e : header.entrySet()) {
                if (e.getKey().equalsIgnoreCase(c) && e.getValue() != null && !String.valueOf(e.getValue()).isBlank()) {
                    return String.valueOf(e.getValue());
                }
            }
        }
        return NOT_IN_ROOTVIEW;
    }

    /**
     * Loads the full data object for the placeholder row, as the UI test does. The DB source reads the CURRENT user, and an API test only
     * has an API user, so the current user is set from it for the load (and cleared again, so nothing leaks to the next test).
     */
    private MergedFinanceApVoucherData load(MergedFinanceApVoucherData placeholder, String methodName) {
        if (placeholder.getScenarioType() == null
                || (placeholder.getSubLedgerInformationList() != null && !placeholder.getSubLedgerInformationList().isEmpty())) {
            return placeholder;
        }
        DriverManager.setCurrentUser(DriverManager.getApiUser());
        try {
            return ApVoucherLazyLoader.forScenario(placeholder, methodName);
        } catch (IllegalStateException e) {
            throw new SkipException("[ApVoucherApiTest] Skipping - insufficient test data for scenario '"
                    + placeholder.getScenarioType() + "': " + e.getMessage());
        } finally {
            DriverManager.unloadCurrentUser();
        }
    }
}
