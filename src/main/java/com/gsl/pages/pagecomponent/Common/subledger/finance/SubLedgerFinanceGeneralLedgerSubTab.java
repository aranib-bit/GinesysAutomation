package com.gsl.pages.pagecomponent.Common.subledger.finance;

import com.gsl.enums.FinanceSubTab;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerFooterBase;
import com.gsl.utils.Selenium.tab.ExtJsTabs;

import java.util.List;

/**
 * Common sub-component for the "General Ledger" vertical sub-tab inside Sub-Ledger Finance tab:
 * "Allow to Transact with these Ledgers" grid and "Applicable Sites" grid.
 * Delegates grid mechanics to {@link TransactLedgersGridUtil}.
 */
public class SubLedgerFinanceGeneralLedgerSubTab {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;
    private final TransactLedgersGridUtil gridUtil;

    public SubLedgerFinanceGeneralLedgerSubTab() {
        this.gridUtil = new TransactLedgersGridUtil(WINDOW_CONTAINER);
    }

    public SubLedgerFinanceGeneralLedgerSubTab switchToSubTab() {
        ExtJsTabs.selectVerticalSubTab(WINDOW_CONTAINER, FinanceSubTab.GENERAL_LEDGER.label());
        return this;
    }

    public SubLedgerFinanceGeneralLedgerSubTab fillLedgers(List<TransactLedgerEntry> entries) {
        switchToSubTab();
        gridUtil.fillLedgers(entries);
        return this;
    }

    public SubLedgerFinanceGeneralLedgerSubTab addLedgerWithSites(String ledgerName, boolean extinct, List<String> sites) {
        switchToSubTab();
        gridUtil.addLedgerWithSites(ledgerName, extinct, sites);
        return this;
    }

    public SubLedgerFinanceGeneralLedgerSubTab clickAddLedgerRow() {
        switchToSubTab();
        gridUtil.clickAddLedgerRow();
        return this;
    }

    public SubLedgerFinanceGeneralLedgerSubTab clickSelectSite() {
        switchToSubTab();
        gridUtil.clickSelectSite();
        return this;
    }

    public TransactLedgersGridUtil gridUtil() {
        return gridUtil;
    }
}
