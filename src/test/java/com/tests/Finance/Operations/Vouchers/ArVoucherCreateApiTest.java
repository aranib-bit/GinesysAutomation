package com.tests.Finance.Operations.Vouchers;

import com.gsl.annotations.FrameworkAnnotation;
import com.gsl.annotations.TestCaseId;
import com.gsl.api.client.ArVoucherApiClient;
import com.gsl.api.core.ApiSessionBundle;
import com.gsl.api.integration.ArVoucherApiRequestMapper;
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
import com.gsl.reports.ApiValidationReporter;
import com.gsl.reports.ArVoucherExtentDescriptionLogger;
import com.gsl.reports.DbGatheringExtentLogger;
import com.gsl.reports.ReportLogger;
import com.gsl.reports.StepExecutor;
import com.gsl.testdata.UserCredential;
import com.gsl.testdata.dto.MergedFinanceArVoucherData;
import com.gsl.utils.dataprovider.MergedFinArVoucherDataSupplier;
import com.gsl.utils.dataprovider.source.finance.ArVoucherLazyLoader;
import com.gsl.utils.dataprovider.source.finance.PendingDocumentRecheck;
import com.gsl.validation.api.ApiCheckRow;
import com.gsl.validation.db.finance.ARVoucherDbValidator;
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
 * AR Voucher through WEBAPI: run mode = API (no browser). Each test executes the SAME test-data object the matching UI test in
 * {@code CreateArVoucher} fills the form from, and differs only in how it is executed (a request is posted instead of a form filled). The request is
 * built by {@link ArVoucherApiRequestMapper}; the result is read back, validated against the database like the UI test, and every API call is
 * schema-validated as in the AP API tests ({@code SchemaValidationLog}). Refusal scenarios are posted spoiled and must be refused.
 *
 * <p>Runs only when asked for ({@code -Dfw.type=API} or {@code -Dexec.speed=FAST}), so existing suites are unchanged.
 */
public class ArVoucherCreateApiTest extends WebApiTest {

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceARVoucher",
            operation = AppOperation.ADD, scopes = TestScope.MANDATORY, type = TestType.API, platform = ApiPlatform.WEBAPI)
    @TestCaseId("FIN-AR-API-ADD-DOC")
    @Test(description = "Create AR Voucher - receipt with/without document adjustment through WebAPI",
            dataProvider = "FinanceArVoucherData", dataProviderClass = MergedFinArVoucherDataSupplier.class)
    public void createArVoucherViaApi(UserCredential user, MergedFinanceArVoucherData placeholder) {
        run(placeholder, "createArVoucherViaApi");
    }

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceARVoucher",
            operation = AppOperation.ADD, scopes = TestScope.REGRESSION, type = TestType.API, platform = ApiPlatform.WEBAPI)
    @TestCaseId("FIN-AR-API-ADD-NEG")
    @Test(description = "Create AR Voucher - Negative and Boundary through WebAPI",
            dataProvider = "FinanceArVoucherData", dataProviderClass = MergedFinArVoucherDataSupplier.class)
    public void createArVoucherNegativeBoundaryViaApi(UserCredential user, MergedFinanceArVoucherData placeholder) {
        run(placeholder, "createArVoucherNegativeBoundaryViaApi");
    }

    private void run(MergedFinanceArVoucherData placeholder, String methodName) {
        try {
            execute(load(placeholder, methodName));
        } finally {
            DocumentReservationRegistry.releaseCurrentThread();
            ReferenceSiteAmountRegistry.releaseCurrentThread();
            com.gsl.database.reservation.DataClaims.releaseCurrentThread();
            com.gsl.api.validator.schema.SchemaValidationLog.end();
        }
    }

    /** Why a scenario has no API check, or null when it has one. */
    private static String notApplicableReason(com.gsl.utils.dataprovider.fixture.finance.ArVoucherScenarioType s) {
        if (s == null) return null;
        return switch (s) {
            case NEG_BLANK_MANDATORY_REFERENCE -> "Skipped - the mandatory-Reference rule is a form validation (a company setting the grid enforces); the API request has no equivalent check.";
            case NEG_DOC_SCHEME_EXHAUSTED -> "Skipped - not built yet: needs an exhausted scheme provisioned (DB mode) and the voucher counter checked before and after.";
            default -> null;
        };
    }

    private void execute(MergedFinanceArVoucherData data) {
        String notApplicable = notApplicableReason(data.getScenarioType());
        if (notApplicable != null) {
            DbGatheringExtentLogger.log(data);
            throw new SkipException(notApplicable);
        }
        boolean refusal = ArVoucherApiRequestMapper.isRefusalScenario(data.getScenarioType());
        DbGatheringExtentLogger.log(data);
        ArVoucherExtentDescriptionLogger.log(data);
        ActualResultsHolder.get().setVoucherType("AR");
        ActualResultsHolder.get().setTestData(data);
        ActualResultsHolder.get().setApiRun(true);
        if (refusal) {
            ActualResultsHolder.get().setUiOwnerSite("n/a - request refused");
            ActualResultsHolder.get().setUiCashBank("n/a - request refused");
        }

        if (com.gsl.validation.ValidationSwitches.run(com.gsl.validation.ValidationSwitches.Area.API)) {
            com.gsl.api.validator.schema.SchemaValidationLog.begin(refusal);
        }
        final ApiSessionBundle[] session = new ApiSessionBundle[1];
        StepExecutor.step("Login via WebAPI", () -> session[0] = session());
        ArVoucherApiClient ar = session[0].getArVoucherApiClient();

        final ArVoucherApiRequestMapper.Mapped[] mapped = new ArVoucherApiRequestMapper.Mapped[1];
        StepExecutor.step("Resolve references via API", () -> {
            mapped[0] = refusal ? ArVoucherApiRequestMapper.negative(data, session[0]) : ArVoucherApiRequestMapper.map(data, session[0]);
            // re-read what the data source reserved (select-document AND FIFO); does nothing when the thread recorded no claims
            if (!refusal) PendingDocumentRecheck.verifyCurrentThread();
        });
        ArVoucherApiRequestMapper.Mapped m = mapped[0];
        m.log().forEach(ReportLogger::api);
        com.gsl.reports.ReservedDataReporter.render();
        if (!refusal) align(data, m);

        VoucherSaveCtx ctx = new VoucherSaveCtx();
        boolean adjusting = m.selectDocuments() != null || (data.getSelectDocumentList() != null && !data.getSelectDocumentList().isEmpty());
        if (!refusal && adjusting) {
            StepExecutor.step("Capture Pre-Save DB State (finpost snapshot)", () -> VoucherDbContextBuilder.capturePreState(data));
        }
        final ApiResult[] result = new ApiResult[1];
        StepExecutor.step(refusal ? "Post invalid AR Voucher via API" : "Create AR Voucher via API", () -> {
            VoucherDbContextBuilder.markSaveStart();
            Response raw = ar.createArVoucherExpectFailure(m.request());   // never throws on a refusal: the status is asserted
            result[0] = ApiResult.from(raw);
        });

        ApiResult r = result[0];
        String code = r.jsonString("result.code");
        String docNo = r.jsonString("result.docScheme");
        if (refusal) {
            boolean refused = r.status() >= 400 || "false".equalsIgnoreCase(r.jsonString("success"))
                    || (r.body() != null && r.body().replaceAll("\\s+", "").contains("\"Error\":{"));
            boolean created = !refused && code != null && code.matches("\\d+");
            ApiAssert api = ApiAssert.on("Response")
                    .that("server refuses the request", "HTTP >= 400 or an error body", "HTTP " + r.status() + ", success=" + r.jsonString("success"), refused)
                    .that("no voucher created", "no voucher code", code == null ? "none" : code, !created);
            StepExecutor.step("Verify refusal (API)", () -> {
                Map<String, String> titles = new LinkedHashMap<>();
                titles.put("Response", "API response (a refusal is expected)");
                ApiValidationReporter.report(new ArrayList<>(api.rows()), titles, "POST Finance/api/vouchers/ar (" + r.status() + ", " + r.durationMs() + " ms)");
                api.rows().stream().filter(row -> !row.passed()).forEach(row -> ctx.softAssert.fail(
                        row.group() + " / " + row.check() + ": expected " + row.expected() + ", got " + row.actual()));
            });
            schemaStep(ctx, data, null);
            VoucherSaveFlowSteps.finalizeAsserts(ctx);
            return;
        }

        ApiAssert api = ApiAssert.on("Response")
                .statusIn(r, 200, 201)
                .jsonEquals(r, "success", true)
                .jsonNotBlank(r, "result.docScheme")
                .jsonNotBlank(r, "result.code");
        List<ApiCheckRow> rows = new ArrayList<>(api.rows());
        StepExecutor.step("Verify Save Result (API)", () -> {
            if (api.allPassed() && code != null && code.matches("\\d+")) {
                ctx.docNo = docNo;
                ReportLogger.api("[AR API] created {} (vchcode={}) in {} ms", docNo, code, r.durationMs());
                String status = ar.fetchDocumentStatus(Long.parseLong(code), m.owner().ouCode(), m.owner().empCode());
                rows.addAll(ApiAssert.on("Response").that("rootview status", "P or U", String.valueOf(status),
                        "P".equals(status) || "U".equals(status)).rows());
            }
            Map<String, String> titles = new LinkedHashMap<>();
            titles.put("Response", "API response and read-back");
            ApiValidationReporter.report(rows, titles, "POST Finance/api/vouchers/ar (" + r.status() + ", " + r.durationMs() + " ms)");
            rows.stream().filter(row -> !row.passed()).forEach(row -> ctx.softAssert.fail(
                    row.group() + " / " + row.check() + ": expected " + row.expected() + ", got " + row.actual()));
        });
        schemaStep(ctx, data, docNo);

        if (adjusting && ctx.docNo != null) {
            StepExecutor.step("Capture Post-Save DB State (finpost snapshot)", VoucherDbContextBuilder::capturePostState);
        }
        if (ctx.docNo != null && com.gsl.validation.ValidationSwitches.run(com.gsl.validation.ValidationSwitches.Area.DB)) {
            VoucherSaveFlowSteps.databaseValidation(ctx, no -> new ARVoucherDbValidator().validate(VoucherDbContextBuilder.build(no, data)));
        }
        VoucherSaveFlowSteps.finalizeAsserts(ctx);
    }

    private static void schemaStep(VoucherSaveCtx ctx, MergedFinanceArVoucherData data, String docNo) {
        if (!com.gsl.api.validator.schema.SchemaValidationLog.isActive()) return;
        StepExecutor.step("Schema Validation (API)", () -> {
            Map<String, String> context = new LinkedHashMap<>();
            context.put("Scenario", String.valueOf(data.getScenarioType()));
            if (docNo != null) context.put("Voucher", docNo);
            com.gsl.reports.SchemaValidationReporter.render(context);
            com.gsl.api.validator.schema.SchemaValidationLog.blockingFailures().forEach(ctx.softAssert::fail);
        });
        com.gsl.api.validator.schema.SchemaValidationLog.end();
    }

    /** What the API accepted can differ from what the data source picked, so the data object is aligned to what was SENT. */
    private static void align(MergedFinanceArVoucherData data, ArVoucherApiRequestMapper.Mapped m) {
        data.setDocumentInformation(m.alignedDocument());
        if (m.selectDocuments() != null) {
            data.setSelectDocumentList(m.selectDocuments());
        }
        if (data.getSubLedgerInformationList().size() > 1) {
            // several sub-ledger rows: each keeps its own amount, only the reference site the API resolved is carried over
            for (int i = 0; i < data.getSubLedgerInformationList().size() && i < m.referenceSites().size(); i++) {
                data.getSubLedgerInformationList().get(i).setReferenceSite(m.referenceSites().get(i));
            }
        } else if (m.rowAmount() != null) {
            com.gsl.testdata.Finance.Operations.Vouchers.ARVoucher.SubLedgerInformation old = data.getSubLedgerInformationList().get(0);
            data.setSubLedgerInformationList(List.of(new com.gsl.testdata.Finance.Operations.Vouchers.ARVoucher.SubLedgerInformation(
                    old.getTestCaseID(), old.getLineNo(), old.getSubLedger(), old.getId(), old.getGeneralLedger(), m.referenceSite(), old.getLedgerNarration(),
                    old.getIsReversal(), m.rowAmount(), old.getAdjustmentType(), old.getPaymentSelection())));
        } else {
            data.getSubLedgerInformationList().get(0).setReferenceSite(m.referenceSite());
        }
    }

    /** Loads the full data object for the placeholder row; the DB source reads the CURRENT user, so it is set from the API user for the load. */
    private MergedFinanceArVoucherData load(MergedFinanceArVoucherData placeholder, String methodName) {
        if (placeholder.getScenarioType() == null
                || (placeholder.getSubLedgerInformationList() != null && !placeholder.getSubLedgerInformationList().isEmpty())) {
            return placeholder;
        }
        DriverManager.setCurrentUser(DriverManager.getApiUser());
        try {
            return ArVoucherLazyLoader.forScenario(placeholder, methodName);
        } catch (IllegalStateException e) {
            throw new SkipException("[ArVoucherCreateApiTest] Skipping - insufficient test data for scenario '" + placeholder.getScenarioType() + "': " + e.getMessage());
        } finally {
            DriverManager.unloadCurrentUser();
        }
    }
}
