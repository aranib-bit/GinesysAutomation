package com.tests.Procurement.Setup;

import com.gsl.driver.DriverManager;
import com.gsl.driver.SessionManager;
import com.gsl.pages.HomePage;
import com.gsl.pages.Procurement.Setup.VendorAdd;
import com.gsl.pages.Procurement.Setup.VendorListPage;
import com.gsl.pages.enums.Procurement.Setup.SetupMenuType;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerMasterWindow;
import com.gsl.reports.DbGatheringExtentLogger;
import com.gsl.reports.ReportLogger;
import com.gsl.reports.StepExecutor;
import com.gsl.reports.StepSummaryBuffer;
import com.gsl.reports.SubLedgerExtentDescriptionLogger;
import com.gsl.testdata.dto.MergedProcurementVendorData;
import com.gsl.testdata.dto.SubLedgerData;
import com.gsl.utils.Log;
import com.gsl.utils.NavigationUtils;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerLazyLoader;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerLiveDbRefs;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerScenarioType;
import com.gsl.utils.dataprovider.fixture.master.VendorScenarioType;
import org.testng.Assert;
import org.testng.SkipException;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Unified, reusable test execution harness for all Sub-Ledger master creation tests
 * (Vendor, Customer, Channel, Sub Ledger - Others, Sub Ledger - Employees).
 */
public final class SubLedgerCreateTestSupport {

    private SubLedgerCreateTestSupport() {}

    public static void executeVendorCreateTest(
            MergedProcurementVendorData data, String methodName, VendorScenarioType defaultScenario) {
        executeSubLedgerCreateTest(
                data,
                defaultScenario,
                d -> d.getScenarioType() != null && d.getHeaderInformation() == null,
                d -> SubLedgerLazyLoader.forVendorScenario(d, methodName),
                MergedProcurementVendorData::setScenarioType,
                DbGatheringExtentLogger::log,
                "Open Procurement → Vendor List",
                home -> NavigationUtils.navigateToProcurementSetupSideMenu(
                        home, SetupMenuType.VENDOR, VendorListPage.class).clickAdd()
        );
    }

    /**
     * Generic Sub-Ledger create test runner handling:
     * 1. Lazy DB resolution inside {@code Resolve Test Data (DB)} step node
     * 2. Extent DB Gathering + Description + Test Data tree logging
     * 3. Login via {@link SessionManager}
     * 4. Navigation & Add modal open + {@code verifyOnThisPage()}
     * 5. Scenario execution + assertion
     */
    @SuppressWarnings("unchecked")
    public static <D extends SubLedgerData & com.gsl.testdata.InvocationData,
            P extends SubLedgerMasterWindow,
            S extends Enum<S> & SubLedgerScenarioType<D, P, SubLedgerLiveDbRefs>>
    void executeSubLedgerCreateTest(
            D data,
            S defaultScenario,
            Predicate<D> isPlaceholder,
            Function<D, D> lazyLoader,
            BiConsumer<D, S> setDefaultScenario,
            Consumer<D> dbGatheringLogger,
            String navigateStepTitle,
            Function<HomePage, P> openAddFormFromHome) {

        if (isPlaceholder.test(data)) {
            Log.debug("[DB mode] Placeholder detected for scenario={}", data.getScenarioType());
            final D placeholder = data;
            final D[] resolved = (D[]) new SubLedgerData[1];
            final IllegalStateException[] skipErr = new IllegalStateException[1];
            final RuntimeException[] otherErr = new RuntimeException[1];
            StepExecutor.step("Resolve Test Data (DB)", () -> {
                try {
                    resolved[0] = lazyLoader.apply(placeholder);
                    if (resolved[0] != null) {
                        StepSummaryBuffer.record("Resolved DB refs for " + resolved[0].getScenarioType()
                                + " (Class=" + resolved[0].getClassName()
                                + ", AR/AP=" + resolved[0].getArApLedger()
                                + ", City=" + resolved[0].getCity() + ")");
                    }
                } catch (IllegalStateException e) {
                    skipErr[0] = e;
                } catch (RuntimeException e) {
                    otherErr[0] = e;
                }
            });
            if (skipErr[0] != null) {
                throw new SkipException("[" + defaultScenario.getClass().getSimpleName()
                        + "] Skipping — insufficient test data for scenario '"
                        + data.getScenarioType() + "': " + skipErr[0].getMessage());
            }
            if (otherErr[0] != null) {
                throw new SkipException("[" + defaultScenario.getClass().getSimpleName()
                        + "] Skipping — DB data load failed for scenario '"
                        + data.getScenarioType() + "': " + otherErr[0].getMessage());
            }
            data = resolved[0];
        }

        if (data.getScenarioType() == null) {
            setDefaultScenario.accept(data, defaultScenario);
        }

        dbGatheringLogger.accept(data);
        SubLedgerExtentDescriptionLogger.log(data);

        final D testData = data;
        final HomePage[] homeRef = new HomePage[1];
        final P[] addRef = (P[]) new SubLedgerMasterWindow[1];

        StepExecutor.step("Login to Application", () -> {
            var u = DriverManager.getCurrentUser();
            homeRef[0] = SessionManager.ensureLoggedIn(u);
            ReportLogger.business("Logged in as: " + u.username());
        });

        StepExecutor.step(navigateStepTitle + " & Open Add Form", () -> {
            addRef[0] = openAddFormFromHome.apply(homeRef[0]);
            addRef[0].verifyOnThisPage();
        });

        S scenario = (S) testData.getScenarioType();
        boolean ok = scenario.execute(testData, addRef[0]);
        Assert.assertTrue(ok, "Sub-Ledger scenario behaviour failed: " + scenario);
    }
}
