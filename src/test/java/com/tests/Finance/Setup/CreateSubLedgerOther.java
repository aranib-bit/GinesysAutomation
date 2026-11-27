package com.tests.Finance.Setup;

import com.gsl.annotations.FrameworkAnnotation;
import com.gsl.annotations.TestCaseId;
import com.gsl.enums.AppOperation;
import com.gsl.enums.TestAuthor;
import com.gsl.pages.Finance.Setup.SubLedgerOtherListPage;
import com.gsl.pages.enums.Finance.Setup.SetupMenuType;
import com.gsl.pages.enums.topmenucomponent.MainModuleType;
import com.gsl.reports.DbGatheringExtentLogger;
import com.gsl.testdata.dto.MergedSubLedgerOtherData;
import com.gsl.utils.NavigationUtils;
import com.gsl.utils.dataprovider.MergedSubLedgerOtherDataSupplier;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerLazyLoader;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerOtherScenarioType;
import com.tests.Procurement.Setup.SubLedgerCreateTestSupport;
import com.tests.WebTest;
import org.testng.annotations.Test;

/**
 * End-to-end automated test for creating Sub Ledger - Others in Finance -> Setup -> Chart of Accounts -> Sub Ledger - Others.
 */
public class CreateSubLedgerOther extends WebTest {

    @FrameworkAnnotation(
            value = TestAuthor.ARANI,
            module = MainModuleType.FINANCE,
            subModule = "Sub Ledger - Others",
            operation = AppOperation.ADD
    )
    @TestCaseId("FIN-SLO-ADD-POS")
    @Test(
            description = "Create Sub Ledger - Others – Positive Scenarios",
            dataProvider = "subLedgerOtherDataSupplier",
            dataProviderClass = MergedSubLedgerOtherDataSupplier.class
    )
    public void createSubLedgerOther(MergedSubLedgerOtherData data) {
        execute(data, "createSubLedgerOther", SubLedgerOtherScenarioType.POSITIVE_ALL_FIELDS);
    }

    @FrameworkAnnotation(
            value = TestAuthor.ARANI,
            module = MainModuleType.FINANCE,
            subModule = "Sub Ledger - Others",
            operation = AppOperation.ADD
    )
    @TestCaseId("FIN-SLO-ADD-NEG")
    @Test(
            description = "Create Sub Ledger - Others – Negative & Boundary Validation Scenarios",
            dataProvider = "subLedgerOtherDataSupplier",
            dataProviderClass = MergedSubLedgerOtherDataSupplier.class
    )
    public void createSubLedgerOtherNegativeBoundary(MergedSubLedgerOtherData data) {
        execute(data, "createSubLedgerOtherNegativeBoundary", SubLedgerOtherScenarioType.NEGATIVE_UI_MANDATORY_BLANK_ID);
    }

    private static void execute(
            MergedSubLedgerOtherData data, String methodName, SubLedgerOtherScenarioType defaultScenario) {
        SubLedgerCreateTestSupport.executeSubLedgerCreateTest(
                data,
                defaultScenario,
                d -> d.getScenarioType() != null && d.getSubLedgerId() == null,
                d -> SubLedgerLazyLoader.forSubLedgerOtherScenario(d, methodName),
                MergedSubLedgerOtherData::setScenarioType,
                DbGatheringExtentLogger::log,
                "Open Finance → Sub Ledger - Others List",
                home -> NavigationUtils.navigateToFinanceSetupSideMenu(
                        home, com.gsl.pages.enums.Finance.MainMenuType.SETUP, SetupMenuType.SUBLEDGEROTHERS, SubLedgerOtherListPage.class).clickAdd()
        );
    }
}
