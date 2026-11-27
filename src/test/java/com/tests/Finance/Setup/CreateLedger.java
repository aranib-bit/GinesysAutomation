package com.tests.Finance.Setup;

import com.gsl.annotations.FrameworkAnnotation;
import com.gsl.annotations.TestCaseId;
import com.gsl.driver.DriverManager;
import com.gsl.driver.SessionManager;
import com.gsl.enums.AppOperation;
import com.gsl.enums.TestAuthor;
import com.gsl.pages.Finance.Setup.LedgerAdd;
import com.gsl.pages.Finance.Setup.LedgerListPage;
import com.gsl.pages.HomePage;
import com.gsl.pages.enums.Finance.Setup.SetupMenuType;
import com.gsl.pages.enums.topmenucomponent.MainModuleType;
import com.gsl.reports.DbGatheringExtentLogger;
import com.gsl.reports.ReportLogger;
import com.gsl.reports.StepExecutor;
import com.gsl.reports.StepSummaryBuffer;
import com.gsl.testdata.dto.MergedFinanceLedgerData;
import com.gsl.utils.NavigationUtils;
import com.gsl.utils.dataprovider.MergedFinanceLedgerDataSupplier;
import com.gsl.utils.dataprovider.fixture.master.LedgerScenarioType;
import com.gsl.utils.dataprovider.source.finance.ApiLedgerDataSource;
import com.gsl.utils.dataprovider.source.finance.DbLedgerDataSource;
import com.gsl.config.ConfigFactory;
import com.gsl.enums.TestDataSourceMode;
import com.tests.WebTest;
import org.testng.SkipException;
import org.testng.annotations.Test;

/**
 * End-to-end automated test for Finance -> Setup -> Chart of Accounts -> Ledger.
 */
public class CreateLedger extends WebTest {

    @FrameworkAnnotation(
            value = TestAuthor.ARANI,
            module = MainModuleType.FINANCE,
            subModule = "Ledger",
            operation = AppOperation.ADD
    )
    @TestCaseId("FIN-GL-ADD-POS")
    @Test(
            description = "Create Ledger – Positive Scenarios",
            dataProvider = "ledgerDataSupplier",
            dataProviderClass = MergedFinanceLedgerDataSupplier.class
    )
    public void createLedger(MergedFinanceLedgerData data) {
        execute(data, "createLedger", LedgerScenarioType.POSITIVE_ALL_FIELDS);
    }

    @FrameworkAnnotation(
            value = TestAuthor.ARANI,
            module = MainModuleType.FINANCE,
            subModule = "Ledger",
            operation = AppOperation.ADD
    )
    @TestCaseId("FIN-GL-ADD-NEG")
    @Test(
            description = "Create Ledger – Negative & Boundary Validation Scenarios",
            dataProvider = "ledgerDataSupplier",
            dataProviderClass = MergedFinanceLedgerDataSupplier.class
    )
    public void createLedgerNegativeBoundary(MergedFinanceLedgerData data) {
        execute(data, "createLedgerNegativeBoundary", LedgerScenarioType.NEGATIVE_UI_MANDATORY_BLANK_NAME);
    }

    private static void execute(
            MergedFinanceLedgerData data, String methodName, LedgerScenarioType defaultScenario) {
        if (data.getScenarioType() != null && data.getLedgerName() == null) {
            final MergedFinanceLedgerData placeholder = data;
            final MergedFinanceLedgerData[] resolved = new MergedFinanceLedgerData[1];
            final RuntimeException[] err = new RuntimeException[1];
            final TestDataSourceMode mode = TestDataSourceMode.from(ConfigFactory.getConfig().testDataSource());
            StepExecutor.step("Resolve Test Data (" + mode.name() + ")", () -> {
                try {
                    resolved[0] = switch (mode) {
                        case DB -> DbLedgerDataSource.loadFreshForScenario(placeholder, methodName);
                        case API -> ApiLedgerDataSource.loadFreshForScenario(placeholder, methodName);
                        case EXCEL -> placeholder;
                    };
                    if (resolved[0] != null) {
                        StepSummaryBuffer.record("Resolved " + mode.name() + " refs for " + resolved[0].getScenarioType()
                                + " (Group=" + resolved[0].getGroupName()
                                + ", City=" + resolved[0].getCity() + ")");
                    }
                } catch (RuntimeException e) {
                    err[0] = e;
                }
            });
            if (err[0] != null) {
                throw new SkipException("[CreateLedger] Skipping: " + err[0].getMessage());
            }
            data = resolved[0];
        }
        if (data.getScenarioType() == null) {
            data.setScenarioType(defaultScenario);
        }

        DbGatheringExtentLogger.log(data);

        final MergedFinanceLedgerData testData = data;
        final HomePage[] homeRef = new HomePage[1];
        final LedgerAdd[] addRef = new LedgerAdd[1];

        StepExecutor.step("Login to Application", () -> {
            var u = DriverManager.getCurrentUser();
            homeRef[0] = SessionManager.ensureLoggedIn(u);
            ReportLogger.business("Logged in as: " + u.username());
        });

        StepExecutor.step("Open Finance → Ledger List & Open Add Form", () -> {
            LedgerListPage listPage = NavigationUtils.navigateToFinanceSetupSideMenu(
                    homeRef[0], com.gsl.pages.enums.Finance.MainMenuType.SETUP, SetupMenuType.LEDGER, LedgerListPage.class);
            addRef[0] = listPage.clickAdd();
        });

        testData.getScenarioType().execute(testData, addRef[0]);
    }
}
