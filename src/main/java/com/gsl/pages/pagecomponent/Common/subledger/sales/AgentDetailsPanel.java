package com.gsl.pages.pagecomponent.Common.subledger.sales;

import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.pages.pagecomponent.Common.subledger.common.DocumentSettingsPanel;
import com.gsl.utils.Selenium.field.Combo;
import com.gsl.utils.Selenium.field.TextField;
import org.openqa.selenium.By;

/**
 * L3 Section for "Agent Details" inside Sub-Ledger Sales tab:
 * Agent Name combo and Commission % numeric field.
 */
public class AgentDetailsPanel {

    public static final String ACTIVE_TAB_CONTAINER = DocumentSettingsPanel.ACTIVE_TAB_CONTAINER;

    private static final class Loc {
        private static final By AGENT_NAME_INPUT = By.xpath(ACTIVE_TAB_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.AGENT_NAME.label() + "')]]/following-sibling::div//input");
        private static final By COMMISSION_INPUT = By.xpath(ACTIVE_TAB_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.COMMISSION.label() + "')]]/following-sibling::div//input");
    }

    public AgentDetailsPanel selectAgentName(String agentName) {
        if (agentName != null && !agentName.isBlank()) {
            Combo.select(Loc.AGENT_NAME_INPUT, SubLedgerFieldLabel.AGENT_NAME.label(), agentName);
        }
        return this;
    }

    public AgentDetailsPanel setCommissionPct(String commissionPct) {
        if (commissionPct != null && !commissionPct.isBlank()) {
            TextField.set(Loc.COMMISSION_INPUT, SubLedgerFieldLabel.COMMISSION.label(), commissionPct);
        }
        return this;
    }
}
