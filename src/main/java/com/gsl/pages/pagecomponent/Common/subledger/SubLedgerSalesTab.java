package com.gsl.pages.pagecomponent.Common.subledger;

import com.gsl.enums.SubLedgerTab;
import com.gsl.pages.enums.master.CreditRuleViolationOption;
import com.gsl.pages.pagecomponent.Common.subledger.common.DocumentSettingsPanel;
import com.gsl.pages.pagecomponent.Common.subledger.common.LogisticsPanel;
import com.gsl.pages.pagecomponent.Common.subledger.sales.AgentDetailsPanel;
import com.gsl.pages.pagecomponent.Common.subledger.sales.CreditSettingsPanel;
import com.gsl.pages.pagecomponent.Common.subledger.sales.CreditVerificationPanel;
import com.gsl.utils.Selenium.tab.ExtJsTabs;

/**
 * L2 Tab Coordinator for "Sales" inside any Sub-Ledger Add/Edit modal window.
 * Composes L3 sections only (zero field locators):
 * <ul>
 *   <li>{@link #documentSettings()}: Trade Group, Sales Term, Sales Form (disabled on Vendor clstype='S')</li>
 *   <li>{@link #agentDetails()}: Agent Name, Commission %</li>
 *   <li>{@link #creditSettings()}: Credit Rating, Invoice Due Date days, Interest %</li>
 *   <li>{@link #creditVerification()}: Credit Rule violation depends on + 4 dependent children</li>
 *   <li>{@link #outgoingLogistics()}: Outgoing Logistics Applicable</li>
 * </ul>
 */
public class SubLedgerSalesTab {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    private final DocumentSettingsPanel documentSettings = new DocumentSettingsPanel();
    private final AgentDetailsPanel agentDetails = new AgentDetailsPanel();
    private final CreditSettingsPanel creditSettings = new CreditSettingsPanel();
    private final CreditVerificationPanel creditVerification = new CreditVerificationPanel();
    private final LogisticsPanel outgoingLogistics = new LogisticsPanel();

    public SubLedgerSalesTab switchToTab() {
        ExtJsTabs.select(WINDOW_CONTAINER, SubLedgerTab.SALES.label());
        return this;
    }

    public DocumentSettingsPanel documentSettings() { return documentSettings; }
    public AgentDetailsPanel agentDetails() { return agentDetails; }
    public CreditSettingsPanel creditSettings() { return creditSettings; }
    public CreditVerificationPanel creditVerification() { return creditVerification; }
    public LogisticsPanel outgoingLogistics() { return outgoingLogistics; }

    public SubLedgerSalesTab selectTradeGroup(String tradeGroup) {
        documentSettings.selectTradeGroup(tradeGroup);
        return this;
    }

    public SubLedgerSalesTab selectSalesTerm(String salesTerm) {
        documentSettings.selectTerm(salesTerm);
        return this;
    }

    public SubLedgerSalesTab selectSalesForm(String form) {
        documentSettings.selectForm(form);
        return this;
    }

    public SubLedgerSalesTab selectDueDateBasis(String basis) {
        documentSettings.selectDueDateBasis(basis);
        return this;
    }

    public SubLedgerSalesTab selectPriceListName(String priceListName) {
        documentSettings.selectPriceListName(priceListName);
        return this;
    }

    public SubLedgerSalesTab setAgentDetails(String agentName, String commissionPct) {
        agentDetails.selectAgentName(agentName).setCommissionPct(commissionPct);
        return this;
    }

    public SubLedgerSalesTab setCreditSettings(String creditRating, String invoiceDueDateDays, String interestPct) {
        creditSettings.selectCreditRating(creditRating)
                .setInvoiceDueDateDays(invoiceDueDateDays)
                .setInterestChargedPct(interestPct);
        return this;
    }

    public SubLedgerSalesTab setCreditVerification(CreditRuleViolationOption option,
                                                   String creditLimit,
                                                   String tolerancePct,
                                                   String overdueDays,
                                                   String overdueAmount) {
        creditVerification.configureCreditVerification(option, creditLimit, tolerancePct, overdueDays, overdueAmount);
        return this;
    }

    public SubLedgerSalesTab setLogisticsApplicable(boolean applicable) {
        outgoingLogistics.setLogisticsApplicable(applicable);
        return this;
    }
}
