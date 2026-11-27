package com.tests.Finance.Setup;

import com.gsl.annotations.FrameworkAnnotation;
import com.gsl.annotations.TestCaseId;
import com.gsl.enums.AppOperation;
import com.gsl.enums.TestAuthor;
import com.gsl.pages.Finance.Setup.SubLedgerEmployeeListPage;
import com.gsl.pages.enums.Finance.Setup.SetupMenuType;
import com.gsl.pages.enums.topmenucomponent.MainModuleType;
import com.gsl.reports.DbGatheringExtentLogger;
import com.gsl.testdata.dto.MergedSubLedgerEmployeeData;
import com.gsl.utils.NavigationUtils;
import com.gsl.utils.dataprovider.MergedSubLedgerEmployeeDataSupplier;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerEmployeeScenarioType;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerLazyLoader;
import com.tests.Procurement.Setup.SubLedgerCreateTestSupport;
import com.tests.WebTest;
import org.testng.annotations.Test;

/**
 * End-to-end automated test for creating Sub Ledger - Employees in Finance -> Setup -> Chart of Accounts -> Sub Ledger - Employees.
 */
public class CreateSubLedgerEmployee extends WebTest {

    @FrameworkAnnotation(
            value = TestAuthor.ARANI,
            module = MainModuleType.FINANCE,
            subModule = "Sub Ledger - Employees",
            operation = AppOperation.ADD
    )
    @TestCaseId("FIN-SLE-ADD-POS")
    @Test(
            description = "Create Sub Ledger - Employees – Positive Scenarios",
            dataProvider = "subLedgerEmployeeDataSupplier",
            dataProviderClass = MergedSubLedgerEmployeeDataSupplier.class
    )
    public void createSubLedgerEmployee(MergedSubLedgerEmployeeData data) {
        execute(data, "createSubLedgerEmployee", SubLedgerEmployeeScenarioType.POSITIVE_ALL_FIELDS);
    }

    @FrameworkAnnotation(
            value = TestAuthor.ARANI,
            module = MainModuleType.FINANCE,
            subModule = "Sub Ledger - Employees",
            operation = AppOperation.ADD
    )
    @TestCaseId("FIN-SLE-ADD-NEG")
    @Test(
            description = "Create Sub Ledger - Employees – Negative & Boundary Validation Scenarios",
            dataProvider = "subLedgerEmployeeDataSupplier",
            dataProviderClass = MergedSubLedgerEmployeeDataSupplier.class
    )
    public void createSubLedgerEmployeeNegativeBoundary(MergedSubLedgerEmployeeData data) {
        execute(data, "createSubLedgerEmployeeNegativeBoundary", SubLedgerEmployeeScenarioType.NEGATIVE_UI_MANDATORY_BLANK_ID);
    }

    private static void execute(
            MergedSubLedgerEmployeeData data, String methodName, SubLedgerEmployeeScenarioType defaultScenario) {
        SubLedgerCreateTestSupport.executeSubLedgerCreateTest(
                data,
                defaultScenario,
                d -> d.getScenarioType() != null && d.getEmployeeId() == null,
                d -> SubLedgerLazyLoader.forSubLedgerEmployeeScenario(d, methodName),
                MergedSubLedgerEmployeeData::setScenarioType,
                DbGatheringExtentLogger::log,
                "Open Finance → Sub Ledger - Employees List",
                home -> NavigationUtils.navigateToFinanceSetupSideMenu(
                        home, com.gsl.pages.enums.Finance.MainMenuType.SETUP, SetupMenuType.SUBLEDGEREMPLOYEES, SubLedgerEmployeeListPage.class).clickAdd()
        );
    }
}
