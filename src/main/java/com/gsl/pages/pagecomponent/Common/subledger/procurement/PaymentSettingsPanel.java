package com.gsl.pages.pagecomponent.Common.subledger.procurement;

import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.pages.pagecomponent.Common.subledger.common.DependentFieldPanel;
import com.gsl.pages.pagecomponent.Common.subledger.common.DocumentSettingsPanel;
import com.gsl.testdata.scenario.master.DependentFieldRule;
import com.gsl.utils.Selenium.field.Checkbox;
import com.gsl.utils.Selenium.field.LabeledFieldLocator;
import org.openqa.selenium.By;

/**
 * L3 Section for "Payment Settings" inside Sub-Ledger Procurement tab:
 * Allow Cash Discount (parent checkbox) + Discount % and Allowed Days (mandatory dependent children).
 */
public class PaymentSettingsPanel {

    public static final String ACTIVE_TAB_CONTAINER = DocumentSettingsPanel.ACTIVE_TAB_CONTAINER;

    private final String containerScope;

    public PaymentSettingsPanel() {
        this(ACTIVE_TAB_CONTAINER);
    }

    public PaymentSettingsPanel(String containerScope) {
        this.containerScope = containerScope;
    }

    private By cashDiscountChk() {
        return By.xpath(containerScope
                + "//label[contains(normalize-space(),'" + SubLedgerFieldLabel.ALLOW_CASH_DISCOUNT.label() + "')] | "
                + containerScope + "//input[@type='checkbox' and following-sibling::label[contains(normalize-space(),'"
                + SubLedgerFieldLabel.ALLOW_CASH_DISCOUNT.label() + "')]]");
    }

    public PaymentSettingsPanel setAllowCashDiscount(boolean allow) {
        Checkbox.set(cashDiscountChk(), SubLedgerFieldLabel.ALLOW_CASH_DISCOUNT.label(), allow);
        return this;
    }

    /** Generic rule helper for Allow Cash Discount (parent) and Discount % / Allowed Days (children). */
    public DependentFieldPanel cashDiscountRule() {
        return new DependentFieldPanel(containerScope, DependentFieldRule.CASH_DISCOUNT, cashDiscountChk());
    }

    /**
     * Sets Allow Cash Discount and, when ON, the dependent children. A null/blank child is left empty
     * (scenario "blank child"). When OFF the children are not touched.
     */
    public PaymentSettingsPanel setCashDiscount(boolean allow, String pct, String days) {
        DependentFieldPanel rule = cashDiscountRule().setParent(allow);
        if (allow) {
            rule.setChild(SubLedgerFieldLabel.DISCOUNT_PCT, pct);
            rule.setChild(SubLedgerFieldLabel.ALLOWED_DAYS, days);
        }
        return this;
    }
}
