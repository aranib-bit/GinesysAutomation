package com.gsl.pages.pagecomponent.Common.subledger.production;

import com.gsl.pages.enums.master.OverdueActionOption;
import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.pages.pagecomponent.Common.subledger.common.DocumentSettingsPanel;
import com.gsl.utils.Selenium.field.Checkbox;
import com.gsl.utils.Selenium.field.Combo;
import com.gsl.utils.Selenium.field.LabeledFieldLocator;
import com.gsl.utils.Selenium.field.TextField;
import org.openqa.selenium.By;

/**
 * L3 Section for "Manufacturing Settings" inside Sub-Ledger Production tab:
 * Allow Manufacturing Unit Stock Point Selection, Maximum Overdue Days, Overdue Action.
 */
public class ManufacturingSettingsPanel {

    public static final String ACTIVE_TAB_CONTAINER = DocumentSettingsPanel.ACTIVE_TAB_CONTAINER;

    private static final class Loc {
        private static final By ALLOW_MFG_STOCKPOINT_CHK = LabeledFieldLocator.checkboxFor(
                ACTIVE_TAB_CONTAINER, SubLedgerFieldLabel.ALLOW_MFG_UNIT_STOCKPOINT.label());
        private static final By MAX_OVERDUE_DAYS_INPUT = By.xpath(ACTIVE_TAB_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.MAX_OVERDUE_DAYS.label() + "')]]/following-sibling::div//input");
        private static final By OVERDUE_ACTION_INPUT = By.xpath(ACTIVE_TAB_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.OVERDUE_ACTION.label() + "')]]/following-sibling::div//input");
    }

    public ManufacturingSettingsPanel setAllowMfgUnitStockPoint(boolean allow) {
        Checkbox.set(Loc.ALLOW_MFG_STOCKPOINT_CHK, SubLedgerFieldLabel.ALLOW_MFG_UNIT_STOCKPOINT.label(), allow);
        return this;
    }

    public ManufacturingSettingsPanel setMaxOverdueDays(String days) {
        if (days != null && !days.isBlank()) {
            TextField.set(Loc.MAX_OVERDUE_DAYS_INPUT, SubLedgerFieldLabel.MAX_OVERDUE_DAYS.label(), days);
        }
        return this;
    }

    public ManufacturingSettingsPanel selectOverdueAction(OverdueActionOption action) {
        if (action != null) {
            Combo.select(Loc.OVERDUE_ACTION_INPUT, SubLedgerFieldLabel.OVERDUE_ACTION.label(), action);
        }
        return this;
    }

    public ManufacturingSettingsPanel selectOverdueAction(String actionLabel) {
        if (actionLabel != null && !actionLabel.isBlank()) {
            Combo.select(Loc.OVERDUE_ACTION_INPUT, SubLedgerFieldLabel.OVERDUE_ACTION.label(), actionLabel);
        }
        return this;
    }
}
