package com.tests.Finance.Operations.Vouchers;

import com.gsl.annotations.FrameworkAnnotation;
import com.gsl.annotations.TestCaseId;
import com.gsl.api.client.GeneralVoucherApiClient;
import com.gsl.api.core.ApiSessionBundle;
import com.gsl.api.integration.GeneralVoucherApiRequestMapper;
import com.gsl.api.model.generalvoucher.GeneralVoucherRootView;
import com.gsl.api.validator.ApiAssert;
import com.gsl.api.validator.ApiResult;
import com.gsl.driver.DriverManager;
import com.gsl.enums.ApiPlatform;
import com.gsl.enums.AppOperation;
import com.gsl.enums.TestAuthor;
import com.gsl.enums.TestScope;
import com.gsl.enums.TestType;
import com.gsl.enums.VoucherDomain;
import com.gsl.flow.Finance.Operations.Common.VoucherSaveCtx;
import com.gsl.flow.Finance.Operations.Common.VoucherSaveFlowSteps;
import com.gsl.pages.enums.topmenucomponent.MainModuleType;
import com.gsl.reports.ActualResultsHolder;
import com.gsl.reports.ApiValidationReporter;
import com.gsl.reports.DbGatheringExtentLogger;
import com.gsl.reports.GeneralVoucherExtentDescriptionLogger;
import com.gsl.reports.ReportLogger;
import com.gsl.reports.StepExecutor;
import com.gsl.testdata.UserCredential;
import com.gsl.testdata.dto.MergedFinanceGeneralVoucherData;
import com.gsl.utils.dataprovider.MergedFinGeneralVoucherDataSupplier;
import com.gsl.utils.dataprovider.source.finance.GeneralVoucherLazyLoader;
import com.gsl.validation.CombinedValidationError;
import com.gsl.validation.api.ApiCheckRow;
import com.gsl.validation.api.GeneralVoucherApiStateChecks;
import com.gsl.validation.db.finance.GeneralVoucherDbValidator;
import com.gsl.validation.snapshot.DocumentContext;
import com.gsl.validation.snapshot.ExpectedChangeSet;
import com.gsl.validation.snapshot.SnapshotService;
import com.gsl.validation.snapshot.VoucherSnapshot;
import com.gsl.validation.snapshot.VoucherSnapshotValidator;
import com.gsl.validation.snapshot.finance.Aud2SnapshotDao;
import com.gsl.validation.snapshot.finance.GeneralVoucherCreateChangeSets;
import com.gsl.validation.snapshot.finance.VoucherDocumentContextResolver;
import com.tests.WebApiTest;
import io.restassured.response.Response;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * General Voucher through WEBAPI: run mode = API (no browser). Each test executes the SAME test-data object the matching UI test in
 * {@code CreateGeneralVoucher} fills the form from, and differs only in how it is executed (a request is posted instead of a form filled). The
 * request is built by {@link GeneralVoucherApiRequestMapper}; the result is read back, validated against the database like the UI test, and every API
 * call is schema-validated exactly as in the AP API tests ({@code SchemaValidationLog}).
 *
 * <p>Runs only when asked for ({@code -Dfw.type=API} or {@code -Dexec.speed=FAST}), so existing suites are unchanged.
 */
public class GeneralVoucherApiTest extends WebApiTest {

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceGenVoucher",
            operation = AppOperation.ADD, scopes = TestScope.MANDATORY, type = TestType.API, platform = ApiPlatform.WEBAPI)
    @TestCaseId("FIN-GV-API-ADD-COMBO")
    @Test(description = "Create General Voucher - Account Type combinations through WebAPI",
            dataProvider = "FinanceGeneralVoucherDataApi", dataProviderClass = MergedFinGeneralVoucherDataSupplier.class)
    public void createGeneralVoucherViaApi(UserCredential user, MergedFinanceGeneralVoucherData placeholder) {
        run(placeholder, "createGeneralVoucherViaApi", false);
    }

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceGenVoucher",
            operation = AppOperation.ADD, scopes = TestScope.MANDATORY, type = TestType.API, platform = ApiPlatform.WEBAPI)
    @TestCaseId("FIN-GV-API-ADD-MIXED")
    @Test(description = "Create General Voucher - Mixed account types in one voucher through WebAPI",
            dataProvider = "FinanceGeneralVoucherDataApi", dataProviderClass = MergedFinGeneralVoucherDataSupplier.class)
    public void createGeneralVoucherMixedTypesViaApi(UserCredential user, MergedFinanceGeneralVoucherData placeholder) {
        run(placeholder, "createGeneralVoucherMixedTypesViaApi", true);
    }

    private void run(MergedFinanceGeneralVoucherData placeholder, String methodName, boolean mixed) {
        try {
            execute(load(placeholder, methodName, mixed));
        } finally {
            // give back every claim this test took (cheque leaves, reference-site amounts, vouchers) so a parallel/next test can use them
            com.gsl.database.DocumentReservationRegistry.releaseCurrentThread();
            com.gsl.database.ReferenceSiteAmountRegistry.releaseCurrentThread();
            com.gsl.database.reservation.DataClaims.releaseCurrentThread();
            com.gsl.api.validator.schema.SchemaValidationLog.end();
        }
    }

    private void execute(MergedFinanceGeneralVoucherData data) {
        DbGatheringExtentLogger.log(data);
        GeneralVoucherExtentDescriptionLogger.log(data);
        ActualResultsHolder.get().setVoucherType("GV");
        ActualResultsHolder.get().setTestData(data);
        ActualResultsHolder.get().setApiRun(true);

        if (com.gsl.validation.ValidationSwitches.run(com.gsl.validation.ValidationSwitches.Area.API)) {
            com.gsl.api.validator.schema.SchemaValidationLog.begin();
        }
        final ApiSessionBundle[] session = new ApiSessionBundle[1];
        StepExecutor.step("Login via WebAPI", () -> session[0] = session());
        GeneralVoucherApiClient gv = session[0].getGeneralVoucherApiClient();

        final GeneralVoucherApiRequestMapper.Mapped[] mapped = new GeneralVoucherApiRequestMapper.Mapped[1];
        StepExecutor.step("Resolve references via API", () -> mapped[0] = GeneralVoucherApiRequestMapper.map(data, session[0]));
        GeneralVoucherApiRequestMapper.Mapped m = mapped[0];
        m.log().forEach(ReportLogger::api);
        com.gsl.reports.ReservedDataReporter.render();
        // What was sent is what the validators compare against: the header as the API holds it.
        data.setDocumentInformation(m.alignedDocument());

        VoucherSaveCtx ctx = new VoucherSaveCtx();
        final ApiResult[] result = new ApiResult[1];
        final LocalDateTime[] saveStart = new LocalDateTime[1];
        StepExecutor.step("Create General Voucher via API", () -> {
            saveStart[0] = LocalDateTime.now();
            Response raw = gv.createGeneralVoucherExpectFailure(m.request());   // never throws on a refusal: the status is asserted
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
                ReportLogger.api("[GV API] created {} (vchcode={}) in {} ms", docNo, code, result[0].durationMs());
                GeneralVoucherRootView view = gv.fetchRootView(Long.parseLong(code), m.owner().ouCode(), m.owner().empCode());
                String status = view == null ? null : view.getDocumentStatus();
                rows.addAll(ApiAssert.on("Response").that("rootview status", "P or U", String.valueOf(status),
                        "P".equalsIgnoreCase(status) || "U".equalsIgnoreCase(status)).rows());
                GeneralVoucherApiStateChecks.Result state = GeneralVoucherApiStateChecks.created(data, view);
                rows.addAll(state.rows());
            }
            Map<String, String> titles = new LinkedHashMap<>();
            titles.put("Response", "API response and read-back");
            ApiValidationReporter.report(rows, titles, "POST Finance/api/vouchers/general (" + result[0].status() + ", " + result[0].durationMs() + " ms)");
            rows.stream().filter(r -> !r.passed()).forEach(r -> ctx.softAssert.fail(
                    r.group() + " / " + r.check() + ": expected " + r.expected() + ", got " + r.actual()));
        });

        if (com.gsl.api.validator.schema.SchemaValidationLog.isActive()) {
            StepExecutor.step("Schema Validation (API)", () -> {
                Map<String, String> context = new LinkedHashMap<>();
                context.put("Scenario", String.valueOf(data.getScenarioType()));
                context.put("Voucher", String.valueOf(docNo));
                context.put("Rows", String.valueOf(data.getExpenseIncomeDetailList() == null ? 0 : data.getExpenseIncomeDetailList().size()));
                com.gsl.reports.SchemaValidationReporter.render(context);
                com.gsl.api.validator.schema.SchemaValidationLog.blockingFailures().forEach(ctx.softAssert::fail);
            });
            com.gsl.api.validator.schema.SchemaValidationLog.end();
        }

        // The same database validation as the UI test; only possible once a voucher number exists.
        if (ctx.docNo != null && com.gsl.validation.ValidationSwitches.run(com.gsl.validation.ValidationSwitches.Area.DB)) {
            VoucherSaveFlowSteps.databaseValidation(ctx, no -> new GeneralVoucherDbValidator().validate(data, no, saveStart[0]));
            VoucherSaveFlowSteps.softStep(ctx, "Database Snapshot Validation", CombinedValidationError.Kind.SNAPSHOT, () -> {
                // The snapshot engine expects the audit columns (ecode) of the CURRENT user; an API test only has an API user (the same trick the
                // AP lifecycle twin uses), so the current user is set from it while the context and the change set are built, then cleared again.
                DriverManager.setCurrentUser(DriverManager.getApiUser());
                DocumentContext context;
                ExpectedChangeSet changeSet;
                VoucherSnapshot before = new VoucherSnapshot(Collections.emptyMap());
                VoucherSnapshot after;
                try {
                    context = new VoucherDocumentContextResolver().resolve(ctx.docNo, VoucherDomain.GV);
                    after = new SnapshotService(new Aud2SnapshotDao()).capture(context);
                    changeSet = GeneralVoucherCreateChangeSets.build(context, data);
                } finally {
                    DriverManager.unloadCurrentUser();
                }
                VoucherSnapshotValidator validator = new VoucherSnapshotValidator();
                validator.validate("General Voucher Create - Snapshot Validation - [" + ctx.docNo + "]", context, before, after, changeSet);
                validator.assertAll();
                ReportLogger.pass("Snapshot validation complete. Document No: " + ctx.docNo);
            });
        }
        VoucherSaveFlowSteps.finalizeAsserts(ctx);
    }

    /**
     * Loads the full data object for the placeholder row, as the UI test does. The DB source reads the CURRENT user, and an API test only has an
     * API user, so the current user is set from it for the load (and cleared again, so nothing leaks to the next test).
     */
    private MergedFinanceGeneralVoucherData load(MergedFinanceGeneralVoucherData placeholder, String methodName, boolean mixed) {
        if (placeholder.getScenarioType() == null
                || (placeholder.getExpenseIncomeDetailList() != null && !placeholder.getExpenseIncomeDetailList().isEmpty())) {
            return placeholder;
        }
        DriverManager.setCurrentUser(DriverManager.getApiUser());
        try {
            return mixed ? GeneralVoucherLazyLoader.forMixedTypes(placeholder, methodName) : GeneralVoucherLazyLoader.forScenario(placeholder, methodName);
        } catch (IllegalStateException e) {
            throw new SkipException("[GeneralVoucherApiTest] Skipping - insufficient test data for scenario '" + placeholder.getScenarioType() + "': " + e.getMessage());
        } finally {
            DriverManager.unloadCurrentUser();
        }
    }
}
