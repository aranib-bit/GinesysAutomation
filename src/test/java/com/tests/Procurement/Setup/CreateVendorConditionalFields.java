package com.tests.Procurement.Setup;

import com.gsl.annotations.FrameworkAnnotation;
import com.gsl.annotations.TestCaseId;
import com.gsl.enums.AppFeature;
import com.gsl.enums.AppOperation;
import com.gsl.enums.TestAuthor;
import com.gsl.pages.enums.topmenucomponent.MainModuleType;
import com.gsl.testdata.dto.MergedProcurementVendorData;
import com.gsl.utils.dataprovider.MergedVendorConditionalDataSupplier;
import com.gsl.utils.dataprovider.fixture.master.VendorScenarioType;
import com.tests.WebTest;
import org.testng.annotations.Test;

/**
 * Vendor Master conditional-field rules ({@code DependentFieldRule}, LAYER_SEGREGATION_PLAN section 7a):
 * Allow Cash Discount makes Discount Percentage / Allowed Days mandatory (negative when blank);
 * Logistics Applicable allows the optional Enable Bale wise Quantity (positive only).
 * One method; the scenario enum (positive or negative behaviour) drives the flow.
 */
public class CreateVendorConditionalFields extends WebTest {

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.PROCUREMENT, subModule = "Vendor", operation = AppOperation.ADD, features = {
            AppFeature.AUDIT })
    @TestCaseId("PRC-VENDOR-ADD-COND")
    @Test(description = "Create Vendor – Conditional Fields (Cash Discount mandatory children, Logistics optional Bale wise)", dataProvider = "dataSupplier", dataProviderClass = MergedVendorConditionalDataSupplier.class)
    public void createVendorConditionalFields(MergedProcurementVendorData data) {
        SubLedgerCreateTestSupport.executeVendorCreateTest(data, "createVendorConditionalFields",
                VendorScenarioType.POSITIVE_BUSINESS_MANDATORY_CASHDISC_ON_WITH_PCT_DAYS);
    }
}
