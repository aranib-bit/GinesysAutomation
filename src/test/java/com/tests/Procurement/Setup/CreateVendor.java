package com.tests.Procurement.Setup;

import com.gsl.annotations.FrameworkAnnotation;
import com.gsl.annotations.TestCaseId;
import com.gsl.enums.AppFeature;
import com.gsl.enums.AppOperation;
import com.gsl.enums.TestAuthor;
import com.gsl.pages.enums.topmenucomponent.MainModuleType;
import com.gsl.testdata.dto.MergedProcurementVendorData;
import com.gsl.utils.dataprovider.MergedProcVendorDataSupplier;
import com.gsl.utils.dataprovider.fixture.master.VendorScenarioType;
import com.tests.WebTest;
import org.testng.annotations.Test;

/**
 * End-to-end automated test for creating a Vendor Master record in Procurement
 * -> Setup -> Vendor.
 * Validates mandatory fields, downstream transaction fields
 * (Purchase/Service/Sales Invoices),
 * and verifies database persistence across 4 levels.
 */
public class CreateVendor extends WebTest {

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.PROCUREMENT, subModule = "Vendor", operation = AppOperation.ADD, features = {
            AppFeature.AUDIT })
    @TestCaseId("PRC-VENDOR-ADD-POS")
    @Test(description = "Create Vendor – Positive Scenarios (Mandatory, Full Procurement, TDS, GST)", dataProvider = "dataSupplier", dataProviderClass = MergedProcVendorDataSupplier.class)
    public void createVendor(MergedProcurementVendorData data) {
        SubLedgerCreateTestSupport.executeVendorCreateTest(data, "createVendor", VendorScenarioType.POSITIVE_ALL_FIELDS);
    }

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.PROCUREMENT, subModule = "Vendor", operation = AppOperation.ADD)
    @TestCaseId("PRC-VENDOR-ADD-NEG")
    @Test(description = "Create Vendor – Negative & Boundary Form Validations", dataProvider = "dataSupplier", dataProviderClass = MergedProcVendorDataSupplier.class)
    public void createVendorNegativeBoundary(MergedProcurementVendorData data) {
        SubLedgerCreateTestSupport.executeVendorCreateTest(data, "createVendorNegativeBoundary", VendorScenarioType.NEGATIVE_UI_MANDATORY_BLANK_ID);
    }
}
