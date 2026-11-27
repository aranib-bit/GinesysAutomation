package com.tests.SalesDistribution.Setup;

import com.gsl.annotations.FrameworkAnnotation;
import com.gsl.annotations.TestCaseId;
import com.gsl.enums.AppOperation;
import com.gsl.enums.TestAuthor;
import com.gsl.pages.SalesDistribution.Setup.ChannelListPage;
import com.gsl.pages.enums.SalesDistribution.Setup.SetupMenuType;
import com.gsl.pages.enums.topmenucomponent.MainModuleType;
import com.gsl.reports.DbGatheringExtentLogger;
import com.gsl.testdata.dto.MergedSalesChannelData;
import com.gsl.utils.NavigationUtils;
import com.gsl.utils.dataprovider.MergedSalesChannelDataSupplier;
import com.gsl.utils.dataprovider.fixture.master.ChannelScenarioType;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerLazyLoader;
import com.tests.Procurement.Setup.SubLedgerCreateTestSupport;
import com.tests.WebTest;
import org.testng.annotations.Test;

/**
 * End-to-end automated test for creating Channel Master in Sales &amp; Distribution -> Retail -> E-Commerce Masters -> Channel.
 */
public class CreateChannel extends WebTest {

    @FrameworkAnnotation(
            value = TestAuthor.ARANI,
            module = MainModuleType.SALESDISTRUBTION,
            subModule = "Channel",
            operation = AppOperation.ADD
    )
    @TestCaseId("SLS-CHAN-ADD-POS")
    @Test(
            description = "Create Channel – Positive Scenarios",
            dataProvider = "channelDataSupplier",
            dataProviderClass = MergedSalesChannelDataSupplier.class
    )
    public void createChannel(MergedSalesChannelData data) {
        execute(data, "createChannel", ChannelScenarioType.POSITIVE_ALL_FIELDS);
    }

    @FrameworkAnnotation(
            value = TestAuthor.ARANI,
            module = MainModuleType.SALESDISTRUBTION,
            subModule = "Channel",
            operation = AppOperation.ADD
    )
    @TestCaseId("SLS-CHAN-ADD-NEG")
    @Test(
            description = "Create Channel – Negative & Boundary Validation Scenarios",
            dataProvider = "channelDataSupplier",
            dataProviderClass = MergedSalesChannelDataSupplier.class
    )
    public void createChannelNegativeBoundary(MergedSalesChannelData data) {
        execute(data, "createChannelNegativeBoundary", ChannelScenarioType.NEGATIVE_UI_MANDATORY_BLANK_ID);
    }

    private static void execute(
            MergedSalesChannelData data, String methodName, ChannelScenarioType defaultScenario) {
        SubLedgerCreateTestSupport.executeSubLedgerCreateTest(
                data,
                defaultScenario,
                d -> d.getScenarioType() != null && d.getChannelId() == null,
                d -> SubLedgerLazyLoader.forChannelScenario(d, methodName),
                MergedSalesChannelData::setScenarioType,
                DbGatheringExtentLogger::log,
                "Open Sales & Distribution → Channel List",
                home -> NavigationUtils.navigateToSalesDistributionSetupSideMenu(
                        home, SetupMenuType.CHANNEL, ChannelListPage.class).clickAdd()
        );
    }
}
