package com.gsl.pages.pagecomponent.Common.subledger.finance;

import com.gsl.enums.FinanceSubTab;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerFooterBase;
import com.gsl.utils.Selenium.tab.ExtJsTabs;

import java.util.List;

/**
 * Common sub-component for the "TDS" vertical sub-tab inside Sub-Ledger Finance tab:
 * TDS Applicable checkbox, Specify TDS Source, TDS Information grid, Exception Details grid.
 * Delegates grid mechanics to {@link TdsGridUtil}.
 */
public class SubLedgerFinanceTdsSubTab {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;
    private final TdsGridUtil tdsGridUtil;

    public SubLedgerFinanceTdsSubTab() {
        this.tdsGridUtil = new TdsGridUtil(WINDOW_CONTAINER);
    }

    public SubLedgerFinanceTdsSubTab switchToSubTab() {
        ExtJsTabs.selectVerticalSubTab(WINDOW_CONTAINER, FinanceSubTab.TDS.label());
        return this;
    }

    public SubLedgerFinanceTdsSubTab configureTds(boolean applicable, String tdsSource, List<TdsRowEntry> rows) {
        switchToSubTab();
        tdsGridUtil.configureTds(applicable, tdsSource, rows);
        return this;
    }

    public SubLedgerFinanceTdsSubTab setTdsApplicable(boolean applicable, String tdsSource) {
        switchToSubTab();
        tdsGridUtil.setTdsApplicable(applicable);
        if (applicable && tdsSource != null && !tdsSource.isBlank()) {
            tdsGridUtil.selectTdsSource(tdsSource);
        }
        return this;
    }

    public SubLedgerFinanceTdsSubTab addTdsRowWithExceptions(TdsRowEntry row) {
        switchToSubTab();
        tdsGridUtil.addTdsRowWithExceptions(row);
        return this;
    }

    public SubLedgerFinanceTdsSubTab clickAddTdsRow() {
        switchToSubTab();
        tdsGridUtil.clickAddTdsRow();
        return this;
    }

    public SubLedgerFinanceTdsSubTab clickAddExceptionRow() {
        switchToSubTab();
        tdsGridUtil.clickAddExceptionRow();
        return this;
    }

    public TdsGridUtil gridUtil() {
        return tdsGridUtil;
    }
}
