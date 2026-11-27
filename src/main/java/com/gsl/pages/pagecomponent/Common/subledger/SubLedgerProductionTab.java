package com.gsl.pages.pagecomponent.Common.subledger;

import com.gsl.enums.SubLedgerTab;
import com.gsl.pages.enums.master.OverdueActionOption;
import com.gsl.pages.pagecomponent.Common.subledger.production.ManufacturingSettingsPanel;
import com.gsl.utils.Selenium.tab.ExtJsTabs;

/**
 * L2 Tab Coordinator for "Production" inside any Sub-Ledger Add/Edit modal window.
 * Delegates all field interactions to {@link ManufacturingSettingsPanel} (zero field locators).
 */
public class SubLedgerProductionTab {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    private final ManufacturingSettingsPanel manufacturingSettings = new ManufacturingSettingsPanel();

    public SubLedgerProductionTab switchToTab() {
        ExtJsTabs.select(WINDOW_CONTAINER, SubLedgerTab.PRODUCTION.label());
        return this;
    }

    public ManufacturingSettingsPanel manufacturingSettings() {
        return manufacturingSettings;
    }

    public SubLedgerProductionTab setProductionSettings(boolean allowMfgUnitStockPoint, String maxOverdueDays, OverdueActionOption overdueAction) {
        manufacturingSettings.setAllowMfgUnitStockPoint(allowMfgUnitStockPoint)
                .setMaxOverdueDays(maxOverdueDays)
                .selectOverdueAction(overdueAction);
        return this;
    }

    public SubLedgerProductionTab setProductionSettings(String maxDays, String overdueAction, boolean allowMfgUnitStockPoint) {
        manufacturingSettings.setAllowMfgUnitStockPoint(allowMfgUnitStockPoint)
                .setMaxOverdueDays(maxDays)
                .selectOverdueAction(overdueAction);
        return this;
    }
}
