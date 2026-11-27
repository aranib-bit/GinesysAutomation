package com.gsl.pages.pagecomponent.Common.subledger.finance;

import com.gsl.enums.FinanceSubTab;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerFooterBase;
import com.gsl.utils.Selenium.tab.ExtJsTabs;

/**
 * Common sub-component for the "Statutory" vertical sub-tab inside Sub-Ledger
 * Finance tab:
 * Composes {@link RegistrationNumbersPanel} and {@link BankDetailsPanel}.
 *
 * <p>Reference: {@code docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md} section 3.
 */
public class SubLedgerFinanceStatutorySubTab {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    private final RegistrationNumbersPanel registrationNumbersPanel = new RegistrationNumbersPanel();
    private final BankDetailsPanel bankDetailsPanel = new BankDetailsPanel();

    public SubLedgerFinanceStatutorySubTab switchToSubTab() {
        ExtJsTabs.selectVerticalSubTab(WINDOW_CONTAINER, FinanceSubTab.STATUTORY.label());
        return this;
    }

    public RegistrationNumbersPanel registrationNumbers() {
        switchToSubTab();
        return registrationNumbersPanel;
    }

    public BankDetailsPanel bankDetails() {
        switchToSubTab();
        return bankDetailsPanel;
    }

    public SubLedgerFinanceStatutorySubTab setPanDetails(boolean available, String panNo) {
        switchToSubTab();
        registrationNumbersPanel.setPanDetails(available, panNo);
        return this;
    }

    public SubLedgerFinanceStatutorySubTab selectGstCategory(String gstCategory) {
        switchToSubTab();
        registrationNumbersPanel.selectGstCategory(gstCategory);
        return this;
    }

    public SubLedgerFinanceStatutorySubTab setGstin(String gstin) {
        switchToSubTab();
        registrationNumbersPanel.setGstin(gstin);
        return this;
    }

    public SubLedgerFinanceStatutorySubTab selectGstState(String state) {
        switchToSubTab();
        registrationNumbersPanel.selectGstState(state);
        return this;
    }

    public SubLedgerFinanceStatutorySubTab setCinNo(String cinNo) {
        switchToSubTab();
        registrationNumbersPanel.setCinNo(cinNo);
        return this;
    }

    public SubLedgerFinanceStatutorySubTab setBankDetails(String bankName, String accountNo, String ifsc) {
        switchToSubTab();
        bankDetailsPanel.setBankDetails(bankName, accountNo, ifsc);
        return this;
    }

    public SubLedgerFinanceStatutorySubTab setMicrCode(String micr) {
        switchToSubTab();
        bankDetailsPanel.setMicrCode(micr);
        return this;
    }

    public SubLedgerFinanceStatutorySubTab setRtgsCode(String rtgs) {
        switchToSubTab();
        bankDetailsPanel.setRtgsCode(rtgs);
        return this;
    }

    public SubLedgerFinanceStatutorySubTab setChequeLabel(String chequeLabel) {
        switchToSubTab();
        bankDetailsPanel.setChequeLabel(chequeLabel);
        return this;
    }
}
