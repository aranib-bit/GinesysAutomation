package com.gsl.pages.pagecomponent.Common.subledger.common;

import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerFooterBase;
import com.gsl.utils.Selenium.field.Combo;
import org.openqa.selenium.By;

/**
 * Unified document settings panel for Procurement and Sales tabs:
 * Tax Region, Trade Group, Term, Form.
 *
 * <p>Reference: {@code docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md} section 3.
 */
public class DocumentSettingsPanel {

    public static final String ACTIVE_TAB_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER
            + "//div[contains(@class,'x-tabpanel-child') and not(contains(@class,'x-hidden-offsets')) and not(contains(@class,'x-hide-offsets'))]";

    private final String containerScope;

    public DocumentSettingsPanel() {
        this(ACTIVE_TAB_CONTAINER);
    }

    public DocumentSettingsPanel(String containerScope) {
        this.containerScope = containerScope;
    }

    private By taxRegionInput() {
        return By.xpath(containerScope
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.TAX_REGION.label() + "')]]/following-sibling::div//input");
    }

    private By tradeGroupInput() {
        return By.xpath(containerScope
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.TRADE_GROUP.label() + "')]]/following-sibling::div//input");
    }

    private By termInput() {
        return By.xpath(containerScope
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.PURCHASE_TERM.label() + "') or contains(normalize-space(),'" + SubLedgerFieldLabel.SALES_TERM.label() + "') or contains(normalize-space(),'Term')]]/following-sibling::div//input");
    }

    private By formInput() {
        return By.xpath(containerScope
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.PURCHASE_FORM.label() + "') or contains(normalize-space(),'" + SubLedgerFieldLabel.SALES_FORM.label() + "') or contains(normalize-space(),'Form')]]/following-sibling::div//input");
    }

    private By dueDateBasisInput() {
        return By.xpath(containerScope
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.DUE_DATE_BASIS_ON.label() + "') or contains(normalize-space(),'Due Date Basis')]]/following-sibling::div//input");
    }

    private By priceListNameInput() {
        return By.xpath(containerScope
                + "//label[.//span[contains(normalize-space(),'Price List Name')]]/following-sibling::div//input");
    }

    private By allowConsignmentChk() {
        return By.xpath(containerScope
                + "//label[normalize-space()='" + SubLedgerFieldLabel.ALLOW_CONSIGNMENT_PURCHASE.label() + "' or contains(normalize-space(),'Allow Consignment')] | "
                + containerScope + "//input[@type='checkbox' and following-sibling::label[contains(normalize-space(),'Allow Consignment')]]");
    }

    private By cashDiscountChk() {
        return By.xpath(containerScope
                + "//label[contains(normalize-space(),'" + SubLedgerFieldLabel.ALLOW_CASH_DISCOUNT.label() + "') or contains(normalize-space(),'Allow Cash Discount')] | "
                + containerScope + "//input[@type='checkbox' and following-sibling::label[contains(normalize-space(),'Allow Cash Discount')]]");
    }

    public DocumentSettingsPanel selectTaxRegion(String taxRegion) {
        Combo.select(taxRegionInput(), "Tax Region", taxRegion);
        return this;
    }

    public DocumentSettingsPanel selectTradeGroup(String tradeGroup) {
        Combo.select(tradeGroupInput(), "Trade Group", tradeGroup);
        return this;
    }

    public DocumentSettingsPanel selectTerm(String term) {
        Combo.select(termInput(), "Document Term", term);
        return this;
    }

    public DocumentSettingsPanel selectPriceListName(String priceListName) {
        Combo.select(priceListNameInput(), "Price List Name", priceListName);
        return this;
    }

    public DocumentSettingsPanel selectForm(String form) {
        Combo.select(formInput(), "Document Form", form);
        return this;
    }

    public DocumentSettingsPanel selectDueDateBasis(String basis) {
        if (basis != null && !basis.isBlank()) {
            Combo.select(dueDateBasisInput(), "Due Date Basis on", basis);
        }
        return this;
    }

    public DocumentSettingsPanel setAllowConsignment(boolean allow) {
        com.gsl.utils.Selenium.field.Checkbox.set(allowConsignmentChk(), "Allow Consignment Purchase", allow);
        return this;
    }

    public DocumentSettingsPanel setAllowCashDiscount(boolean allow) {
        com.gsl.utils.Selenium.field.Checkbox.set(cashDiscountChk(), "Allow Cash Discount", allow);
        return this;
    }

    /** Generic rule helper for Allow Cash Discount (parent) and Discount % / Allowed Days (children). */
    public DependentFieldPanel cashDiscountRule() {
        return new DependentFieldPanel(containerScope,
                com.gsl.testdata.scenario.master.DependentFieldRule.CASH_DISCOUNT, cashDiscountChk());
    }

    /**
     * Sets Allow Cash Discount and, when ON, the dependent children. A null/blank child is left empty
     * (scenario "blank child"). When OFF the children are not touched.
     */
    public DocumentSettingsPanel setCashDiscount(boolean allow, String pct, String days) {
        DependentFieldPanel rule = cashDiscountRule().setParent(allow);
        if (allow) {
            rule.setChild(SubLedgerFieldLabel.DISCOUNT_PCT, pct);
            rule.setChild(SubLedgerFieldLabel.ALLOWED_DAYS, days);
        }
        return this;
    }
}
