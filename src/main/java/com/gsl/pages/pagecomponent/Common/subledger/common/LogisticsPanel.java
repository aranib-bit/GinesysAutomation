package com.gsl.pages.pagecomponent.Common.subledger.common;

import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.testdata.scenario.master.DependentFieldRule;
import com.gsl.utils.Selenium.field.Checkbox;
import com.gsl.utils.Selenium.field.LabeledFieldLocator;
import org.openqa.selenium.By;

/**
 * Reusable L3 Section for "Incoming Logistics" (Procurement tab) and "Outgoing Logistics" (Sales tab).
 * Eliminates duplicated checkbox locators across tabs per {@code PAGE_COMPONENT_OBJECT_GUIDE.md} section 3.
 */
public class LogisticsPanel {

    public static final String ACTIVE_TAB_CONTAINER = DocumentSettingsPanel.ACTIVE_TAB_CONTAINER;

    private final String containerScope;

    public LogisticsPanel() {
        this(ACTIVE_TAB_CONTAINER);
    }

    public LogisticsPanel(String containerScope) {
        this.containerScope = containerScope;
    }

    private By logisticsApplicableChk() {
        return LabeledFieldLocator.checkboxFor(containerScope, SubLedgerFieldLabel.LOGISTICS_APPLICABLE.label());
    }

    private By gateEntryApplicableChk() {
        return LabeledFieldLocator.checkboxFor(containerScope, SubLedgerFieldLabel.GATE_ENTRY_APPLICABLE.label());
    }

    private By baleWiseQtyChk() {
        return LabeledFieldLocator.checkboxFor(containerScope, SubLedgerFieldLabel.ENABLE_BALE_WISE_QTY.label());
    }

    public LogisticsPanel setLogisticsApplicable(boolean applicable) {
        Checkbox.set(logisticsApplicableChk(), SubLedgerFieldLabel.LOGISTICS_APPLICABLE.label(), applicable);
        return this;
    }

    public LogisticsPanel setGateEntryApplicable(boolean applicable) {
        Checkbox.set(gateEntryApplicableChk(), SubLedgerFieldLabel.GATE_ENTRY_APPLICABLE.label(), applicable);
        return this;
    }

    public DependentFieldPanel logisticsRule() {
        return new DependentFieldPanel(containerScope, DependentFieldRule.LOGISTICS, logisticsApplicableChk());
    }

    public LogisticsPanel setEnableBaleWiseQty(boolean enabled) {
        Checkbox.set(baleWiseQtyChk(), SubLedgerFieldLabel.ENABLE_BALE_WISE_QTY.label(), enabled);
        return this;
    }
}
