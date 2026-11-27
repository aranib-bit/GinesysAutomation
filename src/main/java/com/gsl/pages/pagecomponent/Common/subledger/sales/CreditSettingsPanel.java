package com.gsl.pages.pagecomponent.Common.subledger.sales;

import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.pages.pagecomponent.Common.subledger.common.DocumentSettingsPanel;
import com.gsl.utils.Selenium.field.Combo;
import com.gsl.utils.Selenium.field.TextField;
import org.openqa.selenium.By;

/**
 * L3 Section for "Credit Settings" inside Sub-Ledger Sales tab:
 * Credit Rating, Invoice Due Date to be considered from (days), Interest Charged for delayed payment (%).
 */
public class CreditSettingsPanel {

    public static final String ACTIVE_TAB_CONTAINER = DocumentSettingsPanel.ACTIVE_TAB_CONTAINER;

    private static final class Loc {
        private static final By CREDIT_RATING_INPUT = By.xpath(ACTIVE_TAB_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.CREDIT_RATING.label() + "')]]/following-sibling::div//input");
        private static final By INVOICE_DUE_DATE_INPUT = By.xpath(ACTIVE_TAB_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.INVOICE_DUE_DATE.label() + "')]]/following-sibling::div//input");
        private static final By INTEREST_CHARGED_INPUT = By.xpath(ACTIVE_TAB_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.INTEREST_CHARGED.label() + "')]]/following-sibling::div//input");
    }

    public CreditSettingsPanel selectCreditRating(String creditRating) {
        if (creditRating != null && !creditRating.isBlank()) {
            Combo.select(Loc.CREDIT_RATING_INPUT, SubLedgerFieldLabel.CREDIT_RATING.label(), creditRating);
        }
        return this;
    }

    public CreditSettingsPanel setInvoiceDueDateDays(String days) {
        if (days != null && !days.isBlank()) {
            TextField.set(Loc.INVOICE_DUE_DATE_INPUT, SubLedgerFieldLabel.INVOICE_DUE_DATE.label(), days);
        }
        return this;
    }

    public CreditSettingsPanel setInterestChargedPct(String interestPct) {
        if (interestPct != null && !interestPct.isBlank()) {
            TextField.set(Loc.INTEREST_CHARGED_INPUT, SubLedgerFieldLabel.INTEREST_CHARGED.label(), interestPct);
        }
        return this;
    }
}
