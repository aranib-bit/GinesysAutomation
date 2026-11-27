package com.gsl.pages.pagecomponent.Common.subledger.procurement;

import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerFooterBase;
import com.gsl.utils.Selenium.field.Checkbox;
import com.gsl.utils.Selenium.field.LabeledFieldLocator;
import org.openqa.selenium.By;

/**
 * Common sub-component for "Incoming Logistics" inside Sub-Ledger Procurement tab:
 * Logistics Applicable, Gate Entry Applicable checkboxes.
 */
public class IncomingLogisticsPanel {

    public static final String ACTIVE_TAB_CONTAINER = com.gsl.pages.pagecomponent.Common.subledger.common.DocumentSettingsPanel.ACTIVE_TAB_CONTAINER;

    private static final class Loc {
        private static final By LOGISTICS_APPLICABLE_CHK = LabeledFieldLocator.checkboxFor(ACTIVE_TAB_CONTAINER, SubLedgerFieldLabel.LOGISTICS_APPLICABLE.label());
        private static final By GATE_ENTRY_APPLICABLE_CHK = LabeledFieldLocator.checkboxFor(ACTIVE_TAB_CONTAINER, SubLedgerFieldLabel.GATE_ENTRY_APPLICABLE.label());
        private static final By BALE_WISE_QTY_CHK = LabeledFieldLocator.checkboxFor(ACTIVE_TAB_CONTAINER, SubLedgerFieldLabel.ENABLE_BALE_WISE_QTY.label());
    }

    public IncomingLogisticsPanel setLogisticsApplicable(boolean applicable) {
        Checkbox.set(Loc.LOGISTICS_APPLICABLE_CHK, SubLedgerFieldLabel.LOGISTICS_APPLICABLE.label(), applicable);
        return this;
    }

    public IncomingLogisticsPanel setGateEntryApplicable(boolean applicable) {
        Checkbox.set(Loc.GATE_ENTRY_APPLICABLE_CHK, SubLedgerFieldLabel.GATE_ENTRY_APPLICABLE.label(), applicable);
        return this;
    }

    /** Generic rule helper for Logistics Applicable (parent) and Enable Bale wise Quantity (optional child). */
    public com.gsl.pages.pagecomponent.Common.subledger.common.DependentFieldPanel logisticsRule() {
        return new com.gsl.pages.pagecomponent.Common.subledger.common.DependentFieldPanel(ACTIVE_TAB_CONTAINER,
                com.gsl.testdata.scenario.master.DependentFieldRule.LOGISTICS, Loc.LOGISTICS_APPLICABLE_CHK);
    }

    public IncomingLogisticsPanel setEnableBaleWiseQty(boolean enabled) {
        Checkbox.set(Loc.BALE_WISE_QTY_CHK, SubLedgerFieldLabel.ENABLE_BALE_WISE_QTY.label(), enabled);
        return this;
    }
}
