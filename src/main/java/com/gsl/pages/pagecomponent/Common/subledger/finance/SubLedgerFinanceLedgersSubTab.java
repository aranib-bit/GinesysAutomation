package com.gsl.pages.pagecomponent.Common.subledger.finance;

import com.gsl.enums.FinanceSubTab;
import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerFooterBase;
import com.gsl.utils.Selenium.field.Combo;
import org.openqa.selenium.By;

/**
 * Common sub-component for the "Ledgers" vertical sub-tab inside Sub-Ledger Finance tab:
 * Purchase Ledger, Purchase Return Ledger.
 */
public class SubLedgerFinanceLedgersSubTab {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    private static final class Loc {
        private static final By SUBTAB_LEDGERS = By.xpath(WINDOW_CONTAINER + "//span[normalize-space()='" + FinanceSubTab.LEDGERS.label() + "' and contains(@class,'x-tab-inner')]");
        private static final By PURCHASE_LEDGER_INPUT = By.xpath(WINDOW_CONTAINER + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.PURCHASE_LEDGER.label() + "') and not(contains(normalize-space(),'Return'))]]/following-sibling::div//input");
        private static final By PURCHASE_RETURN_LEDGER_INPUT = By.xpath(WINDOW_CONTAINER + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.PURCHASE_RETURN_LEDGER.label() + "')]]/following-sibling::div//input");
        private static final By SALES_LEDGER_INPUT = By.xpath(WINDOW_CONTAINER + "//label[.//span[contains(normalize-space(),'Sales Ledger') and not(contains(normalize-space(),'Return'))]]/following-sibling::div//input");
        private static final By SALES_RETURN_LEDGER_INPUT = By.xpath(WINDOW_CONTAINER + "//label[.//span[contains(normalize-space(),'Sales Return Ledger')]]/following-sibling::div//input");
        private static final By SINGULAR_LEDGER_SUBTAB = By.xpath(WINDOW_CONTAINER + "//span[normalize-space()='Ledger' and contains(@class,'x-tab-inner')]");
    }

    public SubLedgerFinanceLedgersSubTab switchToSubTab() {
        if (com.gsl.utils.Selenium.SeleniumUtils.isElementPresent(Loc.SUBTAB_LEDGERS, 1)) {
            com.gsl.utils.Selenium.tab.ExtJsTabs.selectVerticalSubTab(WINDOW_CONTAINER, FinanceSubTab.LEDGERS.label());
        } else if (com.gsl.utils.Selenium.SeleniumUtils.isElementPresent(Loc.SINGULAR_LEDGER_SUBTAB, 1)) {
            com.gsl.utils.Selenium.tab.ExtJsTabs.selectVerticalSubTab(WINDOW_CONTAINER, "Ledger");
        }
        return this;
    }

    public SubLedgerFinanceLedgersSubTab selectPurchaseLedger(String ledger) {
        switchToSubTab();
        setCombo(Loc.PURCHASE_LEDGER_INPUT, SubLedgerFieldLabel.PURCHASE_LEDGER.label(), ledger);
        return this;
    }

    public SubLedgerFinanceLedgersSubTab selectPurchaseReturnLedger(String returnLedger) {
        switchToSubTab();
        setCombo(Loc.PURCHASE_RETURN_LEDGER_INPUT, SubLedgerFieldLabel.PURCHASE_RETURN_LEDGER.label(), returnLedger);
        return this;
    }

    public SubLedgerFinanceLedgersSubTab selectSalesLedger(String ledger) {
        switchToSubTab();
        setCombo(Loc.SALES_LEDGER_INPUT, "Sales Ledger", ledger);
        return this;
    }

    public SubLedgerFinanceLedgersSubTab selectSalesReturnLedger(String returnLedger) {
        switchToSubTab();
        setCombo(Loc.SALES_RETURN_LEDGER_INPUT, "Sales Return Ledger", returnLedger);
        return this;
    }

    private void setCombo(By locator, String fieldLabel, String value) {
        Combo.select(locator, fieldLabel, value);
    }
}
