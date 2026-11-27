package com.tests.API;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.testdata.dto.*;
import com.gsl.utils.dataprovider.fixture.master.*;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;

/**
 * Unit test validating the Sub-Ledger Common Architecture components:
 * Idempotent ID generator constraints, FixtureFactory scenario mappings,
 * template generation, and SubLedgerData contract conformity across all 5
 * domains.
 */
public class SubLedgerArchitectureUnitTest {

    // ── 1. SubLedgerIdGenerator Tests ─────────────────────────────────────────

    @Test
    public void testIdGeneratorLengthAndPrefixConstraints() {
        for (SubLedgerDomain domain : SubLedgerDomain.values()) {
            String id = SubLedgerIdGenerator.generateId(domain);
            Assert.assertNotNull(id, "Generated ID must not be null for domain: " + domain);
            Assert.assertTrue(id.length() <= 25, "Generated ID '" + id + "' exceeds 25-char finsl.slid limit");
            Assert.assertTrue(id.length() >= 15, "Generated ID '" + id + "' is unexpectedly short");

            String expectedPrefix = switch (domain) {
                case VENDOR -> "VN_";
                case CUSTOMER -> "CU_";
                case SUB_LEDGER_OTHER -> "SO_";
                case SUB_LEDGER_EMPLOYEE -> "SE_";
                case CHANNEL -> "CH_";
            };
            Assert.assertTrue(id.startsWith(expectedPrefix),
                    "ID '" + id + "' should start with prefix '" + expectedPrefix + "' for domain: " + domain);
        }
    }

    @Test
    public void testIdResolutionDynamicAndStatic() {
        String fixedId = "CUSTOM_VND_01";
        Assert.assertEquals(SubLedgerIdGenerator.resolveId(fixedId, SubLedgerDomain.VENDOR), fixedId);

        String dynamic1 = SubLedgerIdGenerator.resolveId("DYNAMIC", SubLedgerDomain.CUSTOMER);
        Assert.assertTrue(dynamic1.startsWith("CU_"));
        Assert.assertTrue(dynamic1.length() <= 25);

        String dynamic2 = SubLedgerIdGenerator.resolveId(null, SubLedgerDomain.SUB_LEDGER_OTHER);
        Assert.assertTrue(dynamic2.startsWith("SO_"));

        String dynamic3 = SubLedgerIdGenerator.resolveId("   ", SubLedgerDomain.SUB_LEDGER_EMPLOYEE);
        Assert.assertTrue(dynamic3.startsWith("SE_"));
    }

    // ── 2. FixtureFactory Scenario Mapping Tests ──────────────────────────────

    @Test
    public void testVendorFixtureFactoryMapping() {
        List<VendorScenarioType> pos = VendorFixtureFactory.scenariosFor("createVendor");
        Assert.assertEquals(pos.size(), 6, "Expected 6 positive scenarios for createVendor");
        Assert.assertTrue(pos.contains(VendorScenarioType.POSITIVE_UI_AND_BUSINESS_MANDATORY));
        Assert.assertTrue(pos.contains(VendorScenarioType.POSITIVE_ALL_FIELDS));
        Assert.assertTrue(pos.contains(VendorScenarioType.POSITIVE_BUSINESS_MANDATORY_TDS_194Q));
        Assert.assertTrue(pos.contains(VendorScenarioType.POSITIVE_BUSINESS_MANDATORY_GST_REGISTERED));
        Assert.assertTrue(pos.contains(VendorScenarioType.POSITIVE_UI_AND_BUSINESS_MANDATORY_GST_UNREGISTERED));
        Assert.assertTrue(pos.contains(VendorScenarioType.POSITIVE_TAB_FULL_GENERAL_SHIPPING_COPY_BILLING));

        List<VendorScenarioType> neg = VendorFixtureFactory.scenariosFor("createVendorNegativeBoundary");
        Assert.assertEquals(neg.size(), 11, "Expected 11 negative/boundary scenarios for createVendorNegativeBoundary");
        Assert.assertTrue(neg.contains(VendorScenarioType.NEGATIVE_UI_MANDATORY_BLANK_ID));
        Assert.assertTrue(neg.contains(VendorScenarioType.NEGATIVE_UI_MANDATORY_DUPLICATE_ID));
        Assert.assertTrue(neg.contains(VendorScenarioType.BOUNDARY_ALL_FIELDS_MAX_LEN_NAME));

        List<VendorScenarioType> unknown = VendorFixtureFactory.scenariosFor("unknownMethod");
        Assert.assertTrue(unknown.isEmpty(), "Unknown method should map to empty list (no default fallthrough)");
    }

    @Test
    public void testCustomerFixtureFactoryMapping() {
        List<CustomerScenarioType> pos = CustomerFixtureFactory.scenariosFor("createCustomer");
        Assert.assertEquals(pos.size(), 5);
        Assert.assertTrue(pos.contains(CustomerScenarioType.POSITIVE_UI_AND_BUSINESS_MANDATORY));
        Assert.assertTrue(pos.contains(CustomerScenarioType.POSITIVE_ALL_FIELDS));
        Assert.assertTrue(pos.contains(CustomerScenarioType.POSITIVE_TAB_FULL_SALES));

        List<CustomerScenarioType> neg = CustomerFixtureFactory.scenariosFor("createCustomerNegativeBoundary");
        Assert.assertEquals(neg.size(), 9);
        Assert.assertTrue(neg.contains(CustomerScenarioType.NEGATIVE_UI_MANDATORY_BLANK_ID));
        Assert.assertTrue(neg.contains(CustomerScenarioType.BOUNDARY_ALL_FIELDS_MAX_LEN_NAME));
    }

    @Test
    public void testSubLedgerOtherFixtureFactoryMapping() {
        List<SubLedgerOtherScenarioType> pos = SubLedgerOtherFixtureFactory.scenariosFor("createSubLedgerOther");
        Assert.assertEquals(pos.size(), 5);
        Assert.assertTrue(pos.contains(SubLedgerOtherScenarioType.POSITIVE_UI_AND_BUSINESS_MANDATORY));
        Assert.assertTrue(pos.contains(SubLedgerOtherScenarioType.POSITIVE_ALL_FIELDS));

        List<SubLedgerOtherScenarioType> neg = SubLedgerOtherFixtureFactory
                .scenariosFor("createSubLedgerOtherNegativeBoundary");
        Assert.assertEquals(neg.size(), 6);
        Assert.assertTrue(neg.contains(SubLedgerOtherScenarioType.NEGATIVE_UI_MANDATORY_BLANK_ID));
    }

    @Test
    public void testSubLedgerEmployeeFixtureFactoryMapping() {
        List<SubLedgerEmployeeScenarioType> pos = SubLedgerEmployeeFixtureFactory
                .scenariosFor("createSubLedgerEmployee");
        Assert.assertEquals(pos.size(), 5);
        Assert.assertTrue(pos.contains(SubLedgerEmployeeScenarioType.POSITIVE_ALL_FIELDS));

        List<SubLedgerEmployeeScenarioType> neg = SubLedgerEmployeeFixtureFactory
                .scenariosFor("createSubLedgerEmployeeNegativeBoundary");
        Assert.assertEquals(neg.size(), 6);
    }

    @Test
    public void testChannelFixtureFactoryMapping() {
        List<ChannelScenarioType> pos = ChannelFixtureFactory.scenariosFor("createChannel");
        Assert.assertEquals(pos.size(), 4);
        Assert.assertTrue(pos.contains(ChannelScenarioType.POSITIVE_TAB_FULL_GENERAL_MARKETPLACE));
        Assert.assertTrue(pos.contains(ChannelScenarioType.POSITIVE_ALL_FIELDS));

        List<ChannelScenarioType> neg = ChannelFixtureFactory.scenariosFor("createChannelNegativeBoundary");
        Assert.assertEquals(neg.size(), 6);
    }

    // ── 3. Template Generation & Contract Verification ────────────────────────

    @Test
    public void testVendorTemplateContract() {
        SubLedgerLiveDbRefs refs = SubLedgerLiveDbRefs.builder().build();
        MergedProcurementVendorData data = VendorScenarioType.POSITIVE_ALL_FIELDS.loadData(refs);

        Assert.assertNotNull(data);
        Assert.assertEquals(data.getDomain(), SubLedgerDomain.VENDOR);
        Assert.assertEquals(data.getScenarioType(), VendorScenarioType.POSITIVE_ALL_FIELDS);
        Assert.assertNotNull(data.getSubLedgerId());
        Assert.assertTrue(data.getSubLedgerId().startsWith("VN_"));
        Assert.assertNotNull(data.getSubLedgerName());
        Assert.assertEquals(data.getClassName(), refs.getClassName());
        Assert.assertEquals(data.getArApLedger(), refs.getArApLedgerName());
        Assert.assertTrue(data.isTdsApplicable());
    }

    @Test
    public void testCustomerTemplateContract() {
        SubLedgerLiveDbRefs refs = SubLedgerLiveDbRefs.builder().build();
        MergedSalesCustomerData data = CustomerScenarioType.POSITIVE_TAB_FULL_SALES.loadData(refs);

        Assert.assertNotNull(data);
        Assert.assertEquals(data.getDomain(), SubLedgerDomain.CUSTOMER);
        Assert.assertEquals(data.getScenarioType(), CustomerScenarioType.POSITIVE_TAB_FULL_SALES);
        Assert.assertNotNull(data.getSubLedgerId());
        Assert.assertTrue(data.getSubLedgerId().startsWith("CU_"));
        Assert.assertNotNull(data.getSubLedgerName());
        Assert.assertEquals(data.getClassName(), refs.getClassName());
    }

    @Test
    public void testSubLedgerOtherTemplateContract() {
        SubLedgerLiveDbRefs refs = SubLedgerLiveDbRefs.builder().build();
        MergedSubLedgerOtherData data = SubLedgerOtherScenarioType.POSITIVE_TAB_FULL_GENERAL_GST.loadData(refs);

        Assert.assertNotNull(data);
        Assert.assertEquals(data.getDomain(), SubLedgerDomain.SUB_LEDGER_OTHER);
        Assert.assertEquals(data.getScenarioType(), SubLedgerOtherScenarioType.POSITIVE_TAB_FULL_GENERAL_GST);
        Assert.assertTrue(data.getSubLedgerId().startsWith("SO_"));
    }

    @Test
    public void testSubLedgerEmployeeTemplateContract() {
        SubLedgerLiveDbRefs refs = SubLedgerLiveDbRefs.builder().build();
        MergedSubLedgerEmployeeData data = SubLedgerEmployeeScenarioType.POSITIVE_UI_AND_BUSINESS_MANDATORY.loadData(refs);

        Assert.assertNotNull(data);
        Assert.assertEquals(data.getDomain(), SubLedgerDomain.SUB_LEDGER_EMPLOYEE);
        Assert.assertEquals(data.getScenarioType(), SubLedgerEmployeeScenarioType.POSITIVE_UI_AND_BUSINESS_MANDATORY);
        Assert.assertTrue(data.getSubLedgerId().startsWith("SE_"));
    }

    @Test
    public void testChannelTemplateContract() {
        SubLedgerLiveDbRefs refs = SubLedgerLiveDbRefs.builder().build();
        MergedSalesChannelData data = ChannelScenarioType.POSITIVE_TAB_FULL_GENERAL_MARKETPLACE.loadData(refs);

        Assert.assertNotNull(data);
        Assert.assertEquals(data.getDomain(), SubLedgerDomain.CHANNEL);
        Assert.assertEquals(data.getScenarioType(), ChannelScenarioType.POSITIVE_TAB_FULL_GENERAL_MARKETPLACE);
        Assert.assertTrue(data.getSubLedgerId().startsWith("CH_"));
        Assert.assertTrue(data.isMarketplace());
    }

    @Test
    public void testLedgerThreeDataModes() {
        var excelRows = new com.gsl.utils.dataprovider.source.finance.ExcelLedgerDataSource().load("createLedger");
        Assert.assertEquals(excelRows.size(), 2, "Expected 2 positive Excel rows in Ledger.xlsx");
        Assert.assertTrue(excelRows.stream().anyMatch(r -> r.getScenarioType()
                == com.gsl.utils.dataprovider.fixture.master.LedgerScenarioType.POSITIVE_ALL_FIELDS));

        var dbPlaceholders = new com.gsl.utils.dataprovider.source.finance.DbLedgerDataSource().load("createLedger");
        Assert.assertEquals(dbPlaceholders.size(), 2);

        var apiPlaceholders = new com.gsl.utils.dataprovider.source.finance.ApiLedgerDataSource().load("createLedger");
        Assert.assertEquals(apiPlaceholders.size(), 2);
    }
}
