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
 * Common sub-component for the "Billing Details" vertical sub-tab inside
 * Sub-Ledger General tab:
 * Contact Person, Mobile No, Address, City, District, State, Pincode, Email,
 * Website.
 */
public class SubLedgerBillingDetailsPanel {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    private static final class Loc {
        private static final By SUBTAB_BILLING = By.xpath(
                WINDOW_CONTAINER + "//span[normalize-space()='" + SubLedgerSectionTitle.BILLING_DETAILS.label() + "' and contains(@class,'x-tab-inner')]");
        private static final By CONTACT_PERSON_INPUT = By.xpath(
                WINDOW_CONTAINER
                        + "//input[@placeholder='Name*' or @placeholder='Name' or contains(@placeholder,'Name')] | "
                        + WINDOW_CONTAINER
                        + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.CONTACT_PERSON.label() + "')]]/following-sibling::div//input[1]");
        private static final By MOBILE_INPUT = By.xpath(
                WINDOW_CONTAINER + "//input[contains(@placeholder,'Mobile')] | "
                        + WINDOW_CONTAINER
                        + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.CONTACT_PERSON.label() + "')]]/following-sibling::div//input[contains(@placeholder,'Mobile') or contains(@data-qtip,'Mobile') or position()=2] | "
                        + WINDOW_CONTAINER
                        + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.MOBILE_NUMBER.label() + "')]]/following-sibling::div//input");
        private static final By ADDRESS_INPUT = By.xpath(
                WINDOW_CONTAINER + "//textarea[@placeholder='Address' or contains(@placeholder,'Address')] | "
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
        private static final By EMAIL_INPUT = By.xpath(
                WINDOW_CONTAINER + "//input[contains(@placeholder,'Email')] | "
                        + WINDOW_CONTAINER
                        + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.EMAIL.label() + "')]]/following-sibling::div//input[1]");
        private static final By WEBSITE_INPUT = By.xpath(
                WINDOW_CONTAINER + "//input[contains(@placeholder,'Website') or contains(@placeholder,'website')] | "
                        + WINDOW_CONTAINER
                        + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.WEBSITE.label() + "')]]/following-sibling::div//input");
        private static final By DISTRICT_INPUT = By.xpath(
                WINDOW_CONTAINER + "//input[contains(@placeholder,'District')] | "
                        + WINDOW_CONTAINER
                        + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.DISTRICT.label() + "')]]/following-sibling::div//input");
        private static final By OFFICE_1_INPUT = By.xpath(
                WINDOW_CONTAINER + "//input[contains(@placeholder,'Office No') and not(contains(@placeholder,'2')) and not(contains(@placeholder,'3'))] | "
                        + WINDOW_CONTAINER
                        + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.PHONE_NUMBER.label() + "')]]/following-sibling::div//input[1]");
        private static final By OFFICE_2_INPUT = By.xpath(
                WINDOW_CONTAINER + "//input[contains(@placeholder,'" + SubLedgerFieldLabel.OFFICE_NO_2.label() + "')] | "
                        + WINDOW_CONTAINER
                        + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.OFFICE_NO_2.label() + "')]]/following-sibling::div//input");
        private static final By OFFICE_3_INPUT = By.xpath(
                WINDOW_CONTAINER + "//input[contains(@placeholder,'" + SubLedgerFieldLabel.OFFICE_NO_3.label() + "')] | "
                        + WINDOW_CONTAINER
                        + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.OFFICE_NO_3.label() + "')]]/following-sibling::div//input");
        private static final By RESIDENCE_INPUT = By.xpath(
                WINDOW_CONTAINER + "//input[contains(@placeholder,'" + SubLedgerFieldLabel.RESIDENCE_NO.label() + "')] | "
                        + WINDOW_CONTAINER
                        + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.RESIDENCE_NO.label() + "')]]/following-sibling::div//input");
        private static final By FAX_INPUT = By.xpath(
                WINDOW_CONTAINER + "//input[contains(@placeholder,'" + SubLedgerFieldLabel.FAX_NO.label() + "')] | "
                        + WINDOW_CONTAINER
                        + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.FAX_NO.label() + "')]]/following-sibling::div//input");
        private static final By ALT_EMAIL_INPUT = By.xpath(
                WINDOW_CONTAINER + "//input[contains(@placeholder,'" + SubLedgerFieldLabel.ALTERNATIVE_EMAIL.label() + "') or contains(@placeholder,'Alternative Email')] | "
                        + WINDOW_CONTAINER
                        + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.ALTERNATIVE_EMAIL.label() + "') or contains(normalize-space(),'Alternative Email')]]/following-sibling::div//input");
    }

    public SubLedgerBillingDetailsPanel switchToSubTab() {
        if (SeleniumUtils.isElementPresent(Loc.SUBTAB_BILLING, 1)) {
            SeleniumUtils.click(Loc.SUBTAB_BILLING, WaitType.CLICKABLE, "Sub-Tab: Billing Details",
                    LogCategory.UI_ACTION);
        }
        return this;
    }

    public SubLedgerBillingDetailsPanel setContactPerson(String contactPerson) {
        setInput(Loc.CONTACT_PERSON_INPUT, "Contact Person", contactPerson);
        return this;
    }

    public SubLedgerBillingDetailsPanel setMobileNo(String mobileNo) {
        setInput(Loc.MOBILE_INPUT, "Mobile No", mobileNo);
        return this;
    }

    public SubLedgerBillingDetailsPanel setAddress(String address) {
        setInput(Loc.ADDRESS_INPUT, "Address", address);
        return this;
    }

    public SubLedgerBillingDetailsPanel selectCity(String city) {
        Combo.select(Loc.CITY_INPUT, "City", city);
        return this;
    }

    public SubLedgerBillingDetailsPanel setPinCode(String pinCode) {
        setInput(Loc.PINCODE_INPUT, "Pin Code", pinCode);
        return this;
    }

    public SubLedgerBillingDetailsPanel setEmail(String email) {
        setInput(Loc.EMAIL_INPUT, "Email", email);
        return this;
    }

    public SubLedgerBillingDetailsPanel setWebsite(String website) {
        setInput(Loc.WEBSITE_INPUT, "Website", website);
        return this;
    }

    public SubLedgerBillingDetailsPanel setDistrict(String district) {
        // District is an auto-populated, read-only field derived from City in Ginesys.
        // We do not type into read-only DOM elements to avoid InvalidElementState.
        return this;
    }

    public SubLedgerBillingDetailsPanel setOfficeNo1(String office1) {
        if (office1 != null && !office1.isBlank()) {
            setInput(Loc.OFFICE_1_INPUT, "Office No 1", office1);
        }
        return this;
    }

    public SubLedgerBillingDetailsPanel setOfficeNo2(String office2) {
        if (office2 != null && !office2.isBlank()) {
            setInput(Loc.OFFICE_2_INPUT, "Office No 2", office2);
        }
        return this;
    }

    public SubLedgerBillingDetailsPanel setOfficeNo3(String office3) {
        if (office3 != null && !office3.isBlank()) {
            setInput(Loc.OFFICE_3_INPUT, "Office No 3", office3);
        }
        return this;
    }

    public SubLedgerBillingDetailsPanel setResidenceNo(String resNo) {
        if (resNo != null && !resNo.isBlank()) {
            setInput(Loc.RESIDENCE_INPUT, "Residence No", resNo);
        }
        return this;
    }

    public SubLedgerBillingDetailsPanel setFaxNo(String faxNo) {
        if (faxNo != null && !faxNo.isBlank()) {
            setInput(Loc.FAX_INPUT, "Fax No", faxNo);
        }
        return this;
    }

    public SubLedgerBillingDetailsPanel setAlternativeEmail(String altEmail) {
        if (altEmail != null && !altEmail.isBlank()) {
            setInput(Loc.ALT_EMAIL_INPUT, "Alternative Email", altEmail);
        }
        return this;
    }

    private void setInput(By locator, String label, String value) {
        TextField.set(locator, label, value);
    }
}
