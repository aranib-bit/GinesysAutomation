package com.tests.API;

import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.testdata.dto.MergedProcurementVendorData;
import com.gsl.testdata.scenario.master.DependentFieldRule;
import com.gsl.testdata.scenario.master.DependentFieldRule.Mode;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerLiveDbRefs;
import com.gsl.utils.dataprovider.fixture.master.VendorFixtureFactory;
import com.gsl.utils.dataprovider.fixture.master.VendorScenarioType;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Set;

import static org.testng.Assert.*;

/** Pure-Java checks of the conditional-field rule spec and the scenarios built from it (no browser, no DB). */
public class DependentFieldRuleUnitTest {

    @Test
    public void cashDiscountChildrenAreMandatory() {
        DependentFieldRule r = DependentFieldRule.CASH_DISCOUNT;
        assertEquals(r.parent(), SubLedgerFieldLabel.ALLOW_CASH_DISCOUNT);
        assertEquals(r.children().size(), 2);
        assertEquals(r.child(SubLedgerFieldLabel.DISCOUNT_PCT).mode(), Mode.MANDATORY);
        assertEquals(r.child(SubLedgerFieldLabel.ALLOWED_DAYS).mode(), Mode.MANDATORY);
        assertTrue(r.optionalChildren().isEmpty());
    }

    @Test
    public void logisticsBaleWiseIsOptional() {
        DependentFieldRule r = DependentFieldRule.LOGISTICS;
        assertEquals(r.parent(), SubLedgerFieldLabel.LOGISTICS_APPLICABLE);
        assertEquals(r.child(SubLedgerFieldLabel.ENABLE_BALE_WISE_QTY).mode(), Mode.OPTIONAL);
        assertEquals(r.child(SubLedgerFieldLabel.ENABLE_BALE_WISE_QTY).kind(), DependentFieldRule.Kind.CHECKBOX);
        assertTrue(r.mandatoryChildren().isEmpty());
    }

    @Test
    public void saveBlockedOnlyWhenParentOnAndMandatoryChildMissing() {
        DependentFieldRule cd = DependentFieldRule.CASH_DISCOUNT;
        Set<SubLedgerFieldLabel> none = Set.of();
        assertTrue(cd.expectsSaveBlocked(true, none::contains));
        assertTrue(cd.expectsSaveBlocked(true, Set.of(SubLedgerFieldLabel.DISCOUNT_PCT)::contains));
        assertTrue(cd.expectsSaveBlocked(true, Set.of(SubLedgerFieldLabel.ALLOWED_DAYS)::contains));
        assertFalse(cd.expectsSaveBlocked(true, Set.of(SubLedgerFieldLabel.DISCOUNT_PCT, SubLedgerFieldLabel.ALLOWED_DAYS)::contains));
        assertFalse(cd.expectsSaveBlocked(false, none::contains), "parent off: children ignored");
        assertFalse(DependentFieldRule.LOGISTICS.expectsSaveBlocked(true, none::contains), "optional child never blocks");
    }

    @Test(expectedExceptions = IllegalArgumentException.class)
    public void unknownChildRejected() {
        DependentFieldRule.CASH_DISCOUNT.child(SubLedgerFieldLabel.ENABLE_BALE_WISE_QTY);
    }

    @Test
    public void scenariosMatchRuleExpectations() {
        SubLedgerLiveDbRefs refs = SubLedgerLiveDbRefs.builder().build();
        List<VendorScenarioType> scenarios = VendorFixtureFactory.scenariosFor("createVendorConditionalFields");
        assertEquals(scenarios.size(), 8);
        for (VendorScenarioType s : scenarios) {
            MergedProcurementVendorData d = s.loadData(refs);
            boolean blocked = DependentFieldRule.CASH_DISCOUNT.expectsSaveBlocked(d.isAllowCashDiscount(),
                    label -> label == SubLedgerFieldLabel.DISCOUNT_PCT
                            ? notBlank(d.getCashDiscountPct())
                            : notBlank(d.getCashDiscountAllowedDays()));
            assertEquals(s.isNegative(), blocked, "negative flag must equal rule expectation for " + s);
            if (s.isNegative()) {
                assertNotNull(s.getNegativeValidation());
            }
        }
        assertTrue(VendorScenarioType.POSITIVE_BUSINESS_MANDATORY_LOGISTICS_ON_BALE_ON.loadData(refs).isEnableBaleWiseQty());
        assertFalse(VendorScenarioType.POSITIVE_BUSINESS_MANDATORY_LOGISTICS_ON_BALE_OFF.loadData(refs).isEnableBaleWiseQty());
        assertTrue(VendorScenarioType.POSITIVE_BUSINESS_MANDATORY_LOGISTICS_ON_BALE_OFF.loadData(refs).isLogisticsApplicable());
        assertFalse(VendorScenarioType.POSITIVE_BUSINESS_MANDATORY_LOGISTICS_OFF.loadData(refs).isLogisticsApplicable());
    }

    @Test
    public void existingCreateVendorScenarioSetsUnchanged() {
        assertEquals(VendorFixtureFactory.scenariosFor("createVendor").size(), 6);
        assertEquals(VendorFixtureFactory.scenariosFor("createVendorNegativeBoundary").size(), 11);
    }

    private static boolean notBlank(String v) {
        return v != null && !v.isBlank();
    }
}
