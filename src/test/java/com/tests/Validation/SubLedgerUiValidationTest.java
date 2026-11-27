package com.tests.Validation;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.enums.VoucherDomain;
import com.gsl.validation.ui.UiElementType;
import com.gsl.validation.ui.UiStyleBaseline;
import com.gsl.validation.ui.UiStyleScope;
import com.gsl.validation.ui.UiValidationReporter;
import com.gsl.validation.ui.master.SubLedgerUiSpec;
import com.gsl.validation.ui.master.VendorUiSpec;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * Unit tests verifying Sub-Ledger UI validation components:
 * UiStyleScope, UiStyleBaseline domain-key resolution, VendorUiSpec contract,
 * and UiValidationReporter node ordering.
 */
public class SubLedgerUiValidationTest {

    @AfterMethod
    public void tearDown() {
        UiStyleScope.clear();
    }

    @Test
    public void uiStyleScopeSupportsSubLedgerDomain() {
        UiStyleScope.set(SubLedgerDomain.VENDOR);
        assertEquals(UiStyleScope.sheetName(), "SubLedger");
        assertEquals(UiStyleScope.domainKey(), "VENDOR");
        assertNull(UiStyleScope.voucherDomain());

        UiStyleScope.set(SubLedgerDomain.CUSTOMER);
        assertEquals(UiStyleScope.sheetName(), "SubLedger");
        assertEquals(UiStyleScope.domainKey(), "CUSTOMER");

        UiStyleScope.clear();
        assertNull(UiStyleScope.sheetName());
        assertNull(UiStyleScope.domainKey());
    }

    @Test
    public void uiStyleScopePreservesVoucherDomainBackwardCompatibility() {
        UiStyleScope.set(VoucherDomain.AP);
        assertEquals(UiStyleScope.sheetName(), "AP");
        assertNull(UiStyleScope.domainKey());
        assertEquals(UiStyleScope.voucherDomain(), VoucherDomain.AP);

        UiStyleScope.set(VoucherDomain.GV);
        assertEquals(UiStyleScope.sheetName(), "GV");
        assertNull(UiStyleScope.domainKey());
        assertEquals(UiStyleScope.voucherDomain(), VoucherDomain.GV);

        UiStyleScope.clear();
        assertNull(UiStyleScope.sheetName());
        assertNull(UiStyleScope.voucherDomain());
    }

    @Test
    public void vendorUiSpecConformsToMasterSpecification() {
        VendorUiSpec spec = VendorUiSpec.get();
        assertEquals(spec.domain(), SubLedgerDomain.VENDOR);
        assertEquals(spec.windowTitle(false), "Add Vendor");
        assertEquals(spec.windowTitle(true), "Edit Vendor");
        assertNotNull(spec.windowTitleLocator());
        assertNotNull(spec.saveButtonLocator());
        assertNotNull(spec.closeButtonLocator());

        // Check tabs
        List<SubLedgerUiSpec.TabSpec> tabs = spec.tabs();
        assertEquals(tabs.size(), 6);
        List<String> tabKeys = tabs.stream().map(SubLedgerUiSpec.TabSpec::key).toList();
        assertTrue(tabKeys.containsAll(List.of("GENERAL", "PROCUREMENT", "SALES", "FINANCE", "PRODUCTION", "UDF")));

        // Check header fields
        List<SubLedgerUiSpec.FieldSpec> headers = spec.headerFields();
        assertEquals(headers.size(), 3);
        assertEquals(headers.get(0).componentKey(), "HEADER_ID");
        assertTrue(headers.get(0).required());
        assertEquals(headers.get(1).componentKey(), "HEADER_NAME");
        assertTrue(headers.get(1).required());
        assertEquals(headers.get(2).componentKey(), "HEADER_ALIAS");
        assertFalse(headers.get(2).required());
    }

    @Test
    public void subLedgerNodeOrderingIsStable() {
        List<String> nodes = List.of(
                "Page Footer",
                "Finance",
                "Header Information",
                "General",
                "Window",
                "Tabs",
                "Procurement"
        );
        List<String> ordered = UiValidationReporter.orderNodes(nodes, s -> s, true);
        assertEquals(ordered, List.of(
                "Window",
                "Header Information",
                "Tabs",
                "General",
                "Procurement",
                "Finance",
                "Page Footer"
        ));
    }

    @Test
    public void radioElementTypeDetection() {
        assertEquals(UiElementType.detect("input", "radio", ""), UiElementType.RADIO);
        assertEquals(UiElementType.detect("label", "", "x-form-cb-label x-form-cb-radio"), UiElementType.RADIO);
        assertEquals(UiElementType.parse("Radio"), UiElementType.RADIO);
    }
}
