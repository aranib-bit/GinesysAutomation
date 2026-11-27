package com.tests.SalesDistribution.Setup;

import com.gsl.annotations.FrameworkAnnotation;
import com.gsl.annotations.TestCaseId;
import com.gsl.enums.AppOperation;
import com.gsl.enums.TestAuthor;
import com.gsl.pages.SalesDistribution.Setup.CustomerListPage;
import com.gsl.pages.enums.SalesDistribution.Setup.SetupMenuType;
import com.gsl.pages.enums.topmenucomponent.MainModuleType;
import com.gsl.reports.DbGatheringExtentLogger;
import com.gsl.testdata.dto.MergedSalesCustomerData;
import com.gsl.utils.NavigationUtils;
import com.gsl.utils.dataprovider.MergedSalesCustomerDataSupplier;
import com.gsl.utils.dataprovider.fixture.master.CustomerScenarioType;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerLazyLoader;
import com.tests.Procurement.Setup.SubLedgerCreateTestSupport;
import com.tests.WebTest;
import org.testng.annotations.Test;

/**
 * End-to-end automated test for creating Customer Master in Sales &amp; Distribution -> Setup -> Customer.
 */
public class CreateCustomer extends WebTest {

    @FrameworkAnnotation(
            value = TestAuthor.ARANI,
            module = MainModuleType.SALESDISTRUBTION,
            subModule = "Customer",
            operation = AppOperation.ADD
    )
    @TestCaseId("SLS-CUST-ADD-POS")
    @Test(
            description = "Create Customer – Positive Scenarios",
            dataProvider = "customerDataSupplier",
            dataProviderClass = MergedSalesCustomerDataSupplier.class
    )
    public void createCustomer(MergedSalesCustomerData data) {
        execute(data, "createCustomer", CustomerScenarioType.POSITIVE_ALL_FIELDS);
    }

    @FrameworkAnnotation(
            value = TestAuthor.ARANI,
            module = MainModuleType.SALESDISTRUBTION,
            subModule = "Customer",
            operation = AppOperation.ADD
    )
    @TestCaseId("SLS-CUST-ADD-NEG")
    @Test(
            description = "Create Customer – Negative & Boundary Validation Scenarios",
            dataProvider = "customerDataSupplier",
            dataProviderClass = MergedSalesCustomerDataSupplier.class
    )
    public void createCustomerNegativeBoundary(MergedSalesCustomerData data) {
        execute(data, "createCustomerNegativeBoundary", CustomerScenarioType.NEGATIVE_UI_MANDATORY_BLANK_ID);
    }

    private static void execute(
            MergedSalesCustomerData data, String methodName, CustomerScenarioType defaultScenario) {
        SubLedgerCreateTestSupport.executeSubLedgerCreateTest(
                data,
                defaultScenario,
                d -> d.getScenarioType() != null && d.getCustomerId() == null,
                d -> SubLedgerLazyLoader.forCustomerScenario(d, methodName),
                MergedSalesCustomerData::setScenarioType,
                DbGatheringExtentLogger::log,
                "Open Sales & Distribution → Customer List",
                home -> NavigationUtils.navigateToSalesDistributionSetupSideMenu(
                        home, SetupMenuType.CUSTOMER, CustomerListPage.class).clickAdd()
        );
    }
}
