package com.gsl.pages.pagecomponent.Common.subledger.general;

import com.gsl.enums.LogCategory;
import com.gsl.enums.WaitType;
import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.pages.enums.master.SubLedgerSectionTitle;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerFooterBase;
import com.gsl.utils.Selenium.SeleniumUtils;
import com.gsl.utils.Selenium.field.Combo;
import com.gsl.utils.Selenium.field.TextField;
import org.openqa.selenium.By;

/**
 * Common sub-component for the "Shipping Details" vertical sub-tab inside
 * Sub-Ledger General tab:
 * Same as Billing checkbox, Contact Person, Address, City, Pin, Email, Website.
 */
public class SubLedgerShippingDetailsPanel {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    private static final class Loc {
        private static final By SUBTAB_SHIPPING = By.xpath(
                WINDOW_CONTAINER + "//span[normalize-space()='" + SubLedgerSectionTitle.SHIPPING_DETAILS.label() + "' and contains(@class,'x-tab-inner')]");
        private static final By SAME_AS_BILLING_CHK = By.xpath(WINDOW_CONTAINER
                + "//label[contains(normalize-space(),'" + SubLedgerFieldLabel.SAME_AS_BILLING.label() + "')] | "
                + WINDOW_CONTAINER
                + "//input[@type='checkbox' and following-sibling::label[contains(normalize-space(),'" + SubLedgerFieldLabel.SAME_AS_BILLING.label() + "')]]");
        private static final By CONTACT_PERSON_INPUT = By.xpath(
                WINDOW_CONTAINER + "//input[@placeholder='Name*' or contains(@placeholder,'Name')] | "
                        + WINDOW_CONTAINER
                        + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.CONTACT_PERSON.label() + "')]]/following-sibling::div//input");
        private static final By ADDRESS_INPUT = By.xpath(
                WINDOW_CONTAINER + "//textarea[contains(@placeholder,'Address')] | "
                        + WINDOW_CONTAINER
                        + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.ADDRESS.label() + "')]]/following-sibling::div//textarea | "
                        + WINDOW_CONTAINER
                        + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.ADDRESS.label() + "')]]/following-sibling::div//input");
        private static final By CITY_INPUT = By.xpath(
                WINDOW_CONTAINER + "//input[@placeholder='City' or contains(@placeholder,'City')] | "
                        + WINDOW_CONTAINER
                        + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.CITY.label() + "')]]/following-sibling::div//input");
        private static final By PINCODE_INPUT = By.xpath(
                WINDOW_CONTAINER + "//input[contains(@placeholder,'Pin') or contains(@placeholder,'pin')] | "
                        + WINDOW_CONTAINER
                        + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.PINCODE.label() + "') or contains(normalize-space(),'Pincode')]]/following-sibling::div//input");
    }

    public SubLedgerShippingDetailsPanel switchToSubTab() {
        com.gsl.utils.Selenium.tab.ExtJsTabs.selectVerticalSubTab(WINDOW_CONTAINER, SubLedgerSectionTitle.SHIPPING_DETAILS.label());
        return this;
    }

    public SubLedgerShippingDetailsPanel setSameAsBilling(boolean sameAsBilling) {
        switchToSubTab();
        if (sameAsBilling) {
            if (SeleniumUtils.isElementPresent(Loc.SAME_AS_BILLING_CHK, 2)) {
                SeleniumUtils.click(Loc.SAME_AS_BILLING_CHK, WaitType.CLICKABLE, "Shipping Same as Billing",
                        LogCategory.UI_ACTION);
            }
        }
        return this;
    }

    public SubLedgerShippingDetailsPanel setContactPerson(String contactPerson) {
        setInput(Loc.CONTACT_PERSON_INPUT, "Shipping Contact Person", contactPerson);
        return this;
    }

    public SubLedgerShippingDetailsPanel setAddress(String address) {
        setInput(Loc.ADDRESS_INPUT, "Shipping Address", address);
        return this;
    }

    public SubLedgerShippingDetailsPanel selectCity(String city) {
        Combo.select(Loc.CITY_INPUT, "City", city);
        return this;
    }

    public SubLedgerShippingDetailsPanel setPinCode(String pinCode) {
        setInput(Loc.PINCODE_INPUT, "Shipping Pin Code", pinCode);
        return this;
    }

    private void setInput(By locator, String label, String value) {
        TextField.set(locator, label, value);
    }
}
