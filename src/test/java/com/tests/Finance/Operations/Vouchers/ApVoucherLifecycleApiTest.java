package com.tests.Finance.Operations.Vouchers;

import com.gsl.annotations.FrameworkAnnotation;
import com.gsl.annotations.TestCaseId;
import com.gsl.api.client.ApVoucherApiClient;
import com.gsl.api.core.ApiSessionBundle;
import com.gsl.api.model.common.VoucherActionResponse;
import com.gsl.database.DatabaseManager;
import com.gsl.database.DbAvailability;
import com.gsl.database.dao.finance.FinVchMainDao;
import com.gsl.driver.DriverManager;
import com.gsl.enums.ApiPlatform;
import com.gsl.enums.AppOperation;
import com.gsl.enums.TestAuthor;
import com.gsl.enums.TestScope;
import com.gsl.enums.TestType;
import com.gsl.enums.VoucherDomain;
import com.gsl.flow.Finance.Operations.Common.VoucherEditFlowSteps;
import com.gsl.model.finance.FinVchMain;
import com.gsl.pages.enums.topmenucomponent.MainModuleType;
import com.gsl.reports.ApVoucherExtentDescriptionLogger;
import com.gsl.reports.DbGatheringExtentLogger;
import com.gsl.reports.ReportLogger;
import com.gsl.reports.StepExecutor;
import com.gsl.testdata.Finance.Operations.Vouchers.APVoucher.DocumentInformation;
import com.gsl.testdata.UserCredential;
import com.gsl.testdata.dto.ApiVoucherRef;
import com.gsl.testdata.dto.MergedFinanceApVoucherData;
import com.gsl.utils.dataprovider.MergedFinApVoucherDataSupplier;
import com.gsl.validation.snapshot.DocumentContext;
import com.gsl.validation.snapshot.ExpectedChangeSet;
import com.gsl.validation.snapshot.SnapshotService;
import com.gsl.validation.snapshot.VoucherSnapshot;
import com.gsl.validation.snapshot.VoucherSnapshotValidator;
import com.gsl.validation.snapshot.finance.APVoucherDeleteChangeSets;
import com.gsl.validation.snapshot.finance.APVoucherRevertChangeSets;
import com.gsl.validation.snapshot.finance.Aud2SnapshotDao;
import com.gsl.validation.snapshot.finance.VoucherDocumentContextResolver;
import com.tests.WebApiTest;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.function.Supplier;

/**
 * Revert and Delete of an AP Voucher through WEBAPI: the API twins of {@code RevertApVoucher} and {@code DeleteApVoucher}. Same steps and the
 * same validation (the before/after snapshot diff with {@code APVoucherRevertChangeSets} / {@code APVoucherDeleteChangeSets}), but the action is
 * an API call instead of a click in the list page, and there is no browser.
 *
 * <p>Data: each row is a voucher the API data source created for it ({@code ApiApVoucherLifecycleDataSource}: UNTAGGED and TAGGED), so a twin
 * never consumes a live voucher that a UI row needs (the DB lifecycle sources claim those). The twin methods are routed to that source whatever
 * {@code testdata.source} says; the DB is still used for the snapshot validation when {@code db.available=yes}.
 *
 * <p>Runs only when asked for ({@code -Dexec.speed=FAST} or {@code -Dfw.type=API}), so existing suites are unchanged.
 */
public class ApVoucherLifecycleApiTest extends WebApiTest {

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceAPVoucher",
            operation = AppOperation.REVERT, scopes = TestScope.MANDATORY, type = TestType.API, platform = ApiPlatform.WEBAPI)
    @TestCaseId("FIN-AP-API-REVERT")
    @Test(description = "Revert an existing AP Voucher through WebAPI",
            dataProvider = "FinanceApVoucherData", dataProviderClass = MergedFinApVoucherDataSupplier.class)
    public void revertApVoucherViaApi(UserCredential user, MergedFinanceApVoucherData data) {
        Context c = begin(data, false);
        final VoucherSnapshot[] before = new VoucherSnapshot[1];
        final VoucherSnapshot[] after = new VoucherSnapshot[1];
        final DocumentContext[] ctx = new DocumentContext[1];
        final String[] immediateBefore = new String[1];

        // A Posted voucher that is tagged cannot be reverted until its fintag rows are removed (same ordering as the UI test).
        VoucherEditFlowSteps.untagIfTaggedRegardlessOfStatus(data.getExistingVoucherNo(), new ArrayList<>(), c.ref);

        StepExecutor.step("API Check — Release Status Immediately Before Revert", () -> {
            immediateBefore[0] = c.status();
            Assert.assertNotNull(immediateBefore[0], "[API-Check] voucher " + data.getExistingVoucherNo() + " disappeared before Revert.");
            ReportLogger.business("Release status immediately before Revert action: '" + immediateBefore[0] + "' for voucher: " + data.getExistingVoucherNo());
        });

        if (c.db) {
            StepExecutor.step("Resolve Document Context + Capture BEFORE Snapshot", () -> {
                ctx[0] = withApiUserContext(() -> new VoucherDocumentContextResolver().resolve(data.getExistingVoucherNo(), VoucherDomain.AP));
                before[0] = new SnapshotService(new Aud2SnapshotDao()).capture(ctx[0]);
            });
        }

        StepExecutor.step("Revert AP Voucher via API", () -> {
            VoucherActionResponse r = c.ap.revertApVoucher(c.ref.getVchcode(), c.emp, c.ref.getOuCode());
            Assert.assertTrue(r.allSucceeded(), "[API] Revert refused for " + data.getExistingVoucherNo() + ": " + r.firstFailureMessage());
            ReportLogger.pass("Revert accepted for voucher: " + data.getExistingVoucherNo());
        });

        if (c.db) {
            StepExecutor.step("Capture AFTER Snapshot", () -> after[0] = new SnapshotService(new Aud2SnapshotDao()).capture(ctx[0]));
        }

        StepExecutor.step(c.db ? "Database Validation" : "API Validation", () -> {
            String status = c.status();
            Assert.assertEquals(status, "U", "[API-Validate] voucher " + data.getExistingVoucherNo() + " should be Unposted after Revert (was '" + immediateBefore[0] + "').");
            if (!c.db) {
                ReportLogger.pass("API validated - Revert completed: " + immediateBefore[0] + " -> U for voucher: " + data.getExistingVoucherNo());
                return;
            }
            ExpectedChangeSet changeSet = APVoucherRevertChangeSets.revert(ctx[0], before[0], "U");
            VoucherSnapshotValidator validator = new VoucherSnapshotValidator();
            validator.validate("AP Voucher Revert — Snapshot Validation — [" + data.getExistingVoucherNo() + "]", ctx[0], before[0], after[0], changeSet);
            validator.assertAll();
            ReportLogger.pass("DB validated — Revert completed: " + immediateBefore[0] + " -> U for voucher: " + data.getExistingVoucherNo());
        });
        finishSchemaValidation("Revert", data);
    }

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceAPVoucher",
            operation = AppOperation.DELETE, scopes = TestScope.MANDATORY, type = TestType.API, platform = ApiPlatform.WEBAPI)
    @TestCaseId("FIN-AP-API-DELETE")
    @Test(description = "Delete an existing AP Voucher through WebAPI",
            dataProvider = "FinanceApVoucherData", dataProviderClass = MergedFinApVoucherDataSupplier.class)
    public void deleteApVoucherViaApi(UserCredential user, MergedFinanceApVoucherData data) {
        Context c = begin(data, true);
        final VoucherSnapshot[] before = new VoucherSnapshot[1];
        final VoucherSnapshot[] after = new VoucherSnapshot[1];
        final DocumentContext[] ctx = new DocumentContext[1];

        // A Posted (and possibly tagged) voucher must be untagged and reverted to Unposted before it can be deleted (same ordering as the UI test).
        VoucherEditFlowSteps.untagIfTagged(data.getExistingVoucherNo(), data.getReleaseStatus(), new ArrayList<>(), c.ref);
        VoucherEditFlowSteps.unpostApVoucherViaApi(data.getExistingVoucherNo(), data.getReleaseStatus(), c.ref);

        if (c.db) {
            StepExecutor.step("Resolve Document Context + Capture BEFORE Snapshot", () -> {
                ctx[0] = withApiUserContext(() -> new VoucherDocumentContextResolver().resolve(data.getExistingVoucherNo(), VoucherDomain.AP));
                before[0] = new SnapshotService(new Aud2SnapshotDao()).capture(ctx[0]);
                Assert.assertTrue(before[0].getTable("finvchmain") != null && !before[0].getTable("finvchmain").getRows().isEmpty(),
                        "[DeleteApVoucherViaApi] finvchmain row not found for scheme_docno=" + data.getExistingVoucherNo() + " immediately before delete.");
            });
        }

        StepExecutor.step("Delete AP Voucher via API", () -> {
            VoucherActionResponse r = c.ap.deleteApVoucher(c.ref.getVchcode(), c.emp, c.ref.getOuCode());
            Assert.assertTrue(r.allSucceeded(), "[API] Delete refused for " + data.getExistingVoucherNo() + ": " + r.firstFailureMessage());
            ReportLogger.pass("Deletion accepted for voucher: " + data.getExistingVoucherNo());
        });

        if (c.db) {
            StepExecutor.step("Capture AFTER Snapshot", () -> after[0] = new SnapshotService(new Aud2SnapshotDao()).capture(ctx[0]));
        }

        StepExecutor.step("API Post-Check — voucher no longer exists", () -> {
            String status = c.status();
            Assert.assertNull(status, "[API-PostCheck] voucher " + data.getExistingVoucherNo() + " is still readable through the API (status='" + status + "') after Delete.");
            ReportLogger.pass("API validated — voucher " + data.getExistingVoucherNo() + " no longer exists.");
        });

        if (c.db) {
            StepExecutor.step("Database Validation", () -> {
                ExpectedChangeSet changeSet = APVoucherDeleteChangeSets.delete(ctx[0]);
                VoucherSnapshotValidator validator = new VoucherSnapshotValidator();
                validator.validate("AP Voucher Delete — Snapshot Validation — [" + data.getExistingVoucherNo() + "]", ctx[0], before[0], after[0], changeSet);
                validator.assertAll();
                ReportLogger.pass("DB validated — document rows removed for voucher: " + data.getExistingVoucherNo());
            });
        }
        finishSchemaValidation("Delete", data);
    }

    /** Renders the Schema Validation section and fails the test on any blocking finding (level validation.api.level); always stops collecting. */
    private static void finishSchemaValidation(String operation, MergedFinanceApVoucherData data) {
        if (!com.gsl.api.validator.schema.SchemaValidationLog.isActive()) return;
        try {
            StepExecutor.step("Schema Validation (API)", () -> {
                java.util.Map<String, String> context = new java.util.LinkedHashMap<>();
                context.put("Operation", "AP Voucher " + operation + " (existing voucher)");
                context.put("Voucher", String.valueOf(data.getExistingVoucherNo()));
                context.put("Release status before", String.valueOf(data.getReleaseStatus()));
                com.gsl.reports.SchemaValidationReporter.render(context);
                java.util.List<String> failures = com.gsl.api.validator.schema.SchemaValidationLog.blockingFailures();
                Assert.assertTrue(failures.isEmpty(), "Schema validation failed: " + String.join(" | ", failures));
            });
        } finally {
            com.gsl.api.validator.schema.SchemaValidationLog.end();
        }
    }

    /** Gives back the claim the lifecycle data source took on the voucher it created (and anything else this thread holds). */
    @org.testng.annotations.AfterMethod(alwaysRun = true)
    public void releaseClaims(org.testng.ITestResult result) {
        Object[] params = result == null ? null : result.getParameters();
        if (params != null) {
            for (Object p : params) {
                if (p instanceof MergedFinanceApVoucherData d && d.getApiVoucherRef() != null) {
                    com.gsl.database.DocumentReservationRegistry.release(String.valueOf(d.getApiVoucherRef().getVchcode()));
                }
            }
        }
        com.gsl.database.DocumentReservationRegistry.releaseCurrentThread();
        com.gsl.database.ReferenceSiteAmountRegistry.releaseCurrentThread();
        com.gsl.database.reservation.DataClaims.releaseCurrentThread();
    }

    /** Everything both twins need once the voucher is known: the API client and user, the voucher reference and whether the DB is usable. */
    private final class Context {
        final ApVoucherApiClient ap;
        final long emp;
        final ApiVoucherRef ref;
        final boolean db = DbAvailability.isAvailable();

        Context(ApVoucherApiClient ap, long emp, ApiVoucherRef ref) {
            this.ap = ap;
            this.emp = emp;
            this.ref = ref;
        }

        /** The release status ("P"/"U") of the voucher through the API; null when it cannot be read (for example once deleted). */
        String status() {
            return ap.fetchDocumentStatus(ref.getVchcode(), ref.getOuCode(), emp);
        }
    }

    /**
     * The steps both twins start with, in the UI test's order: the data-gathering report nodes, login, and the pre-check that the voucher exists
     * (read through the API, and through the DB too when it is available, as the UI test does).
     */
    private Context begin(MergedFinanceApVoucherData data, boolean expectRefusedRead) {
        ApiVoucherRef ref = data.getApiVoucherRef();
        Assert.assertNotNull(ref, "[API] the row carries no API voucher reference (the API lifecycle source did not create a voucher).");
        // Schema validation of every API call of the test. A delete ends with an expected "voucher not found" read, so it is begun as a refusal scenario.
        if (com.gsl.validation.ValidationSwitches.run(com.gsl.validation.ValidationSwitches.Area.API)) {
            com.gsl.api.validator.schema.SchemaValidationLog.begin(expectRefusedRead);
        }
        final ApiSessionBundle[] session = new ApiSessionBundle[1];
        StepExecutor.step("Login via WebAPI", () -> session[0] = session());
        Context c = new Context(session[0].getApVoucherApiClient(), Long.parseLong(session[0].getUserId()), ref);

        StepExecutor.step(c.db ? "DB Pre-Check — Verify Document Exists" : "API Pre-Check — Verify Document Exists", () -> {
            String status = c.status();
            Assert.assertNotNull(status, "[API-PreCheck] voucher " + data.getExistingVoucherNo() + " not found through the API; cannot proceed.");
            DocumentInformation info = new DocumentInformation(data.getScenarioTypeLabel(), null, data.getExistingVoucherNo(), null, null, null, null, null);
            if (c.db) {
                FinVchMain header = DatabaseManager.getJdbi().onDemand(FinVchMainDao.class).findBySchemeDocno(data.getExistingVoucherNo()).orElse(null);
                Assert.assertNotNull(header, "[DB-PreCheck] finvchmain row not found for scheme_docno=" + data.getExistingVoucherNo());
                info = new DocumentInformation(data.getScenarioTypeLabel(), null, header.getSchemeDocno(), null, header.getNartext(), header.getVchdt(), header.getRefno(), null);
            }
            data.setDocumentInformation(info);
            ReportLogger.business("Captured release status='" + status + "' (before the action) for voucher: " + data.getExistingVoucherNo());
        });
        DbGatheringExtentLogger.log(data);
        ApVoucherExtentDescriptionLogger.log(data);
        return c;
    }

    /**
     * The snapshot engine resolves the voucher's audit-user expectations from the CURRENT user, and an API test only has an API user, so the current
     * user is set from it while the context is resolved and cleared straight after (nothing leaks to the next test).
     */
    private static <T> T withApiUserContext(Supplier<T> action) {
        DriverManager.setCurrentUser(DriverManager.getApiUser());
        try {
            return action.get();
        } finally {
            DriverManager.unloadCurrentUser();
        }
    }
}
