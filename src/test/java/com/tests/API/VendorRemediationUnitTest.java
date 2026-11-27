package com.tests.API;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.flow.master.SubLedgerDomainFiller;
import com.gsl.testdata.Procurement.Setup.Vendor.VendorGeneralInformation;
import com.gsl.testdata.Procurement.Setup.Vendor.VendorHeaderInformation;
import com.gsl.testdata.dto.MergedProcurementVendorData;
import com.gsl.utils.dataprovider.MergedProcVendorDataSupplier;
import com.gsl.utils.dataprovider.fixture.master.*;
import com.gsl.utils.dataprovider.source.procurement.ApiVendorDataSource;
import com.gsl.utils.dataprovider.source.procurement.ExcelVendorDataSource;
import com.gsl.validation.ui.master.SubLedgerUiSpecRegistry;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Unit test verifying all architectural remediations for Vendor Master creation (VR-01 through VR-21).
 * Fast, offline unit test running without browser or database requirements.
 */
public class VendorRemediationUnitTest {

    @Test
    public void testNegativeScenarioContracts() {
        for (VendorScenarioType s : VendorScenarioType.values()) {
            if (s.isNegative()) {
                Assert.assertNotNull(s.getNegativeValidation(),
                        "Negative scenario " + s + " must define a non-null SubLedgerNegativeValidation (VR-01)");
                Assert.assertNotNull(s.getNegativeValidation().expectedSummary(),
                        "Negative validation summary must not be null for " + s);
                Assert.assertFalse(s.getNegativeValidation().expectedSummary().isBlank(),
                        "Negative validation summary must not be blank for " + s);
                Assert.assertNotNull(s.getNegativeValidation().expectedMessage(),
                        "Negative validation expectedMessage must not be null for " + s);
                Assert.assertFalse(s.getNegativeValidation().expectedMessage().isBlank(),
                        "Negative validation expectedMessage must not be blank for " + s);
            }
        }
    }

    @Test
    public void testNegativeValidationMatcherSpecificity() {
        // VR-17 & Guardrail G24: Matchers must be exact and fail on mismatched messages
        String idDialog = "1. <b>Vendor ID</b>: This field is required.";
        String nameDialog = "1. <b>Name</b>: This field is required.";
        String classDialog = "1. <b>Class</b>: This field is required.";
        String ledgerDialog = "1. <b>Ledger</b>: This field is required.";
        String panDialog = "1. <b>PAN No.</b>: This field is required.";
        String dupDialog = "Vendor ID VND123 already exists.";

        // Positive matches
        Assert.assertTrue(SubLedgerNegativeValidation.BLANK_ID.matches(idDialog), "BLANK_ID should match ID dialog");
        Assert.assertTrue(SubLedgerNegativeValidation.BLANK_NAME.matches(nameDialog), "BLANK_NAME should match name dialog");
        Assert.assertTrue(SubLedgerNegativeValidation.BLANK_CLASS.matches(classDialog), "BLANK_CLASS should match class dialog");
        Assert.assertTrue(SubLedgerNegativeValidation.BLANK_AR_AP_LEDGER.matches(ledgerDialog), "BLANK_AR_AP_LEDGER should match ledger dialog");
        Assert.assertTrue(SubLedgerNegativeValidation.INVALID_PAN.matches(panDialog), "INVALID_PAN should match PAN dialog");
        Assert.assertTrue(SubLedgerNegativeValidation.DUPLICATE_ID.matches(dupDialog), "DUPLICATE_ID should match duplicate dialog");

        // Negative non-matches (cross-check specificity)
        Assert.assertFalse(SubLedgerNegativeValidation.INVALID_PAN.matches(idDialog), "INVALID_PAN must NOT match ID dialog");
        Assert.assertFalse(SubLedgerNegativeValidation.BLANK_ID.matches(panDialog), "BLANK_ID must NOT match PAN dialog");
        Assert.assertFalse(SubLedgerNegativeValidation.BLANK_NAME.matches(idDialog), "BLANK_NAME must NOT match ID dialog");
        Assert.assertFalse(SubLedgerNegativeValidation.BLANK_CLASS.matches(nameDialog), "BLANK_CLASS must NOT match name dialog");

        // Null / blank edge cases
        Assert.assertFalse(SubLedgerNegativeValidation.BLANK_ID.matches(null), "Null message should not match");
        Assert.assertFalse(SubLedgerNegativeValidation.BLANK_ID.matches("   "), "Blank message should not match");
    }

    @Test
    public void testFixtureFactoryScenarioMapping() {
        List<VendorScenarioType> pos = VendorFixtureFactory.scenariosFor("createVendor");
        Assert.assertFalse(pos.isEmpty());
        for (VendorScenarioType s : pos) {
            Assert.assertFalse(s.isNegative(), "Positive test method 'createVendor' should not run negative scenario " + s);
        }

        List<VendorScenarioType> neg = VendorFixtureFactory.scenariosFor("createVendorNegativeBoundary");
        Assert.assertFalse(neg.isEmpty());
        for (VendorScenarioType s : neg) {
            Assert.assertTrue(s.isNegative() || s.name().startsWith("BOUNDARY_") || s.name().startsWith("INLINE_"),
                    "Method 'createVendorNegativeBoundary' should only contain negative/boundary scenarios: " + s);
        }
    }

    @Test
    public void testDomainFillerStrategy() {
        for (SubLedgerDomain domain : SubLedgerDomain.values()) {
            SubLedgerDomainFiller filler = SubLedgerDomainFiller.forDomain(domain);
            Assert.assertNotNull(filler, "SubLedgerDomainFiller strategy must not be null for domain: " + domain);
        }
    }

    @Test
    public void testUiSpecRegistryStrictness() {
        // VR-07: Registry must return spec for registered domains and throw for unregistered domains
        var vendorSpec = SubLedgerUiSpecRegistry.getSpecFor(SubLedgerDomain.VENDOR);
        Assert.assertNotNull(vendorSpec, "SubLedgerUiSpec must not be null for VENDOR");

        // Must throw for unregistered domains rather than silently defaulting to VendorUiSpec
        Assert.assertThrows(IllegalArgumentException.class, () -> SubLedgerUiSpecRegistry.getSpecFor(SubLedgerDomain.CUSTOMER));
        Assert.assertThrows(IllegalArgumentException.class, () -> SubLedgerUiSpecRegistry.getSpecFor(SubLedgerDomain.SUB_LEDGER_EMPLOYEE));
        Assert.assertThrows(IllegalArgumentException.class, () -> SubLedgerUiSpecRegistry.getSpecFor(SubLedgerDomain.SUB_LEDGER_OTHER));
    }

    @Test
    public void testApiDataSourceFailsFast() {
        ApiVendorDataSource apiSource = new ApiVendorDataSource();
        Assert.assertThrows(UnsupportedOperationException.class, () -> apiSource.load("createVendor"));
        Assert.assertThrows(UnsupportedOperationException.class, () -> ApiVendorDataSource.loadFreshForScenario(null, "createVendor"));
    }

    @Test
    public void testSupplierFailsFastOnApiSource() {
        // VR-16: MergedProcVendorDataSupplier must not silently fall back to Excel when source is API
        String prevSource = System.getProperty("testdata.source");
        try {
            System.setProperty("testdata.source", "API");
            Method method = com.tests.Procurement.Setup.CreateVendor.class.getMethod("createVendor", MergedProcurementVendorData.class);
            Assert.assertThrows(UnsupportedOperationException.class, () -> new MergedProcVendorDataSupplier().dataSupplier(method));
        } catch (NoSuchMethodException e) {
            Assert.fail("CreateVendor.createVendor method not found", e);
        } finally {
            if (prevSource != null) {
                System.setProperty("testdata.source", prevSource);
            } else {
                System.clearProperty("testdata.source");
            }
        }
    }

    @Test
    public void testExcelFilteringAndScenarioAssignment() {
        // VR-05: Excel rows must map to concrete VendorScenarioType and filter by method
        Assert.assertEquals(ExcelVendorDataSource.resolveScenarioType("PRC-VENDOR-ADD-01", true),
                VendorScenarioType.POSITIVE_ALL_FIELDS);
        Assert.assertEquals(ExcelVendorDataSource.resolveScenarioType("PRC-VENDOR-ADD-POS-01", true),
                VendorScenarioType.POSITIVE_ALL_FIELDS);
        Assert.assertEquals(ExcelVendorDataSource.resolveScenarioType("NEG_BLANK_ID", false),
                VendorScenarioType.NEGATIVE_UI_MANDATORY_BLANK_ID);
        Assert.assertEquals(ExcelVendorDataSource.resolveScenarioType("BOUND_MAX_LEN_ID", false),
                VendorScenarioType.BOUNDARY_ALL_FIELDS_MAX_LEN_ID);
        Assert.assertEquals(ExcelVendorDataSource.resolveScenarioType("INLINE_EMAIL_FORMAT", false),
                VendorScenarioType.INLINE_TAB_FULL_GENERAL_EMAIL_FORMAT);

        // Unknown negative ID must fail loudly instead of defaulting
        Assert.assertThrows(IllegalStateException.class,
                () -> ExcelVendorDataSource.resolveScenarioType("UNKNOWN_INVALID_SCENARIO_XYZ", false));

        ExcelVendorDataSource excelSource = new ExcelVendorDataSource();
        List<MergedProcurementVendorData> posRows = excelSource.load("createVendor");
        Assert.assertFalse(posRows.isEmpty(), "Excel source should load positive rows for createVendor");
        for (MergedProcurementVendorData row : posRows) {
            Assert.assertNotNull(row.getScenarioType(), "Excel row must have non-null scenarioType assigned");
            Assert.assertFalse(row.getScenarioType().isNegative(), "Positive method must not contain negative scenario");
        }

        List<MergedProcurementVendorData> negRows = excelSource.load("createVendorNegativeBoundary");
        for (MergedProcurementVendorData row : negRows) {
            Assert.assertNotNull(row.getScenarioType(), "Excel row must have non-null scenarioType assigned");
            Assert.assertTrue(row.getScenarioType().isNegative() || row.getScenarioType().name().startsWith("BOUND_"),
                    "Negative method must only contain negative/boundary scenarios");
        }
    }

    @Test
    public void testIdGeneratorConstraintsAndUniqueness() {
        // VR-19: 25-char max boundary ID generation must be unique across calls
        Set<String> generatedIds = new HashSet<>();
        for (int i = 0; i < 10; i++) {
            String maxId = SubLedgerIdGenerator.generateMaxLenId(SubLedgerDomain.VENDOR);
            Assert.assertEquals(maxId.length(), 25, "Max len ID must be exactly 25 chars");
            Assert.assertTrue(maxId.startsWith("V"), "Max len ID must start with prefix V");
            Assert.assertTrue(generatedIds.add(maxId), "Max len ID must be unique across invocations: " + maxId);
        }

        for (SubLedgerDomain domain : SubLedgerDomain.values()) {
            String id = SubLedgerIdGenerator.generateId(domain);
            Assert.assertNotNull(id);
            Assert.assertTrue(id.length() <= 25, "ID length must be <= 25 chars for finsl.slid: " + id);
            Assert.assertTrue(id.startsWith(SubLedgerIdGenerator.getPrefix(domain)), "ID must start with domain prefix: " + id);
        }
    }

    @Test
    public void testMergedProcurementVendorDataFieldConsumption() {
        // VR-04 & VR-19: Email field consumption and duplicate scenario predicate
        VendorGeneralInformation general = VendorGeneralInformation.builder()
                .email("vendor.test@gsl.com")
                .build();
        MergedProcurementVendorData data = MergedProcurementVendorData.builder()
                .generalInformation(general)
                .build();

        Assert.assertEquals(data.getEmail(), "vendor.test@gsl.com", "MergedProcurementVendorData must expose getEmail()");

        data.setScenarioType(VendorScenarioType.NEGATIVE_UI_MANDATORY_DUPLICATE_ID);
        Assert.assertTrue(data.isDuplicateScenario(), "NEGATIVE_UI_MANDATORY_DUPLICATE_ID must be recognized as duplicate scenario");

        data.setScenarioType(VendorScenarioType.POSITIVE_UI_AND_BUSINESS_MANDATORY);
        Assert.assertFalse(data.isDuplicateScenario(), "POSITIVE_UI_AND_BUSINESS_MANDATORY must not be duplicate scenario");
    }
}
