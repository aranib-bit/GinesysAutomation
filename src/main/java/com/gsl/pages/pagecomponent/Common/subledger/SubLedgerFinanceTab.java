package com.gsl.pages.pagecomponent.Common.subledger;

import com.gsl.enums.SubLedgerTab;
import com.gsl.pages.pagecomponent.Common.subledger.finance.SubLedgerFinanceGeneralLedgerSubTab;
import com.gsl.pages.pagecomponent.Common.subledger.finance.SubLedgerFinanceLedgersSubTab;
import com.gsl.pages.pagecomponent.Common.subledger.finance.SubLedgerFinanceStatutorySubTab;
import com.gsl.pages.pagecomponent.Common.subledger.finance.SubLedgerFinanceTdsSubTab;
import com.gsl.utils.Selenium.tab.ExtJsTabs;
import org.openqa.selenium.By;

/**
 * Common Finance tab coordinator inside any Sub-Ledger Add/Edit modal window.
 * Composes vertical sub-tabs:
 * <ul>
 *   <li>{@link #statutory()}: Registration Numbers (PAN, GSTIN, State) and Bank Details</li>
 *   <li>{@link #ledgers()}: Purchase Ledgers and Purchase Return Ledgers</li>
 *   <li>{@link #generalLedger()}: Transact Ledgers and Applicable Sites grids</li>
 *   <li>{@link #tds()}: TDS Applicable, Source, TDS Information, and Exception Details</li>
 * </ul>
 */
public class SubLedgerFinanceTab {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    private static final class Loc {
        private static final By TAB_FINANCE = By.xpath(WINDOW_CONTAINER + "//span[normalize-space()='" + SubLedgerTab.FINANCE.label() + "' and contains(@class,'x-tab-inner')]");
    }

    private final SubLedgerFinanceStatutorySubTab statutorySubTab = new SubLedgerFinanceStatutorySubTab();
    private final SubLedgerFinanceLedgersSubTab ledgersSubTab = new SubLedgerFinanceLedgersSubTab();
    private final SubLedgerFinanceGeneralLedgerSubTab generalLedgerSubTab = new SubLedgerFinanceGeneralLedgerSubTab();
    private final SubLedgerFinanceTdsSubTab tdsSubTab = new SubLedgerFinanceTdsSubTab();

    public SubLedgerFinanceTab switchToTab() {
        ExtJsTabs.select(WINDOW_CONTAINER, SubLedgerTab.FINANCE.label());
        return this;
    }

    // ─── Sub-Component Accessors ──────────────────────────────────────────────

    public SubLedgerFinanceStatutorySubTab statutory() {
        return statutorySubTab;
    }

    public SubLedgerFinanceLedgersSubTab ledgers() {
        return ledgersSubTab;
    }

    public SubLedgerFinanceGeneralLedgerSubTab generalLedger() {
        return generalLedgerSubTab;
    }

    public SubLedgerFinanceTdsSubTab tds() {
        return tdsSubTab;
    }

    // ─── Legacy Sub-Tab Switchers ────────────────────────────────────────────

    public SubLedgerFinanceTab switchToStatutorySubTab() {
        statutorySubTab.switchToSubTab();
        return this;
    }

    public SubLedgerFinanceTab switchToLedgersSubTab() {
        ledgersSubTab.switchToSubTab();
        return this;
    }

    public SubLedgerFinanceTab switchToGeneralLedgerSubTab() {
        generalLedgerSubTab.switchToSubTab();
        return this;
    }

    public SubLedgerFinanceTab switchToTdsSubTab() {
        tdsSubTab.switchToSubTab();
        return this;
    }

    // ─── Convenience Delegation Methods ───────────────────────────────────────

    public SubLedgerFinanceTab setPanDetails(boolean available, String panNo) {
        statutorySubTab.setPanDetails(available, panNo);
        return this;
    }

    public SubLedgerFinanceTab selectGstCategory(String gstCategory) {
        statutorySubTab.selectGstCategory(gstCategory);
        return this;
    }

    public SubLedgerFinanceTab setGstin(String gstin) {
        statutorySubTab.setGstin(gstin);
        return this;
    }

    public SubLedgerFinanceTab selectGstState(String state) {
        statutorySubTab.selectGstState(state);
        return this;
    }

    public SubLedgerFinanceTab setTdsApplicable(boolean applicable, String tdsSource) {
        tdsSubTab.setTdsApplicable(applicable, tdsSource);
        return this;
    }

    public SubLedgerFinanceTab selectPurchaseLedger(String ledger) {
        ledgersSubTab.selectPurchaseLedger(ledger);
        return this;
    }

    public SubLedgerFinanceTab selectPurchaseReturnLedger(String returnLedger) {
        ledgersSubTab.selectPurchaseReturnLedger(returnLedger);
        return this;
    }

    public SubLedgerFinanceTab setCinNo(String cinNo) {
        statutorySubTab.setCinNo(cinNo);
        return this;
    }

    public SubLedgerFinanceTab setBankDetails(String bankName, String accountNo, String ifsc) {
        statutorySubTab.setBankDetails(bankName, accountNo, ifsc);
        return this;
    }

    public SubLedgerFinanceTab setMicrCode(String micr) {
        statutorySubTab.setMicrCode(micr);
        return this;
    }

    public SubLedgerFinanceTab setRtgsCode(String rtgs) {
        statutorySubTab.setRtgsCode(rtgs);
        return this;
    }

    public SubLedgerFinanceTab setBankChequeLabel(String chequeLabel) {
        statutorySubTab.setChequeLabel(chequeLabel);
        return this;
    }
}
