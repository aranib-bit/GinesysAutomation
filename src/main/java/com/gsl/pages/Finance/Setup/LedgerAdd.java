package com.gsl.pages.Finance.Setup;

import com.gsl.enums.LogCategory;
import com.gsl.enums.WaitType;
import com.gsl.pages.Common.DocumentMessageBox;
import com.gsl.pages.VerifiablePage;
import com.gsl.pages.enums.CommonButton;
import com.gsl.pages.enums.master.LedgerFieldLabel;
import com.gsl.pages.enums.master.LedgerNatureOption;
import com.gsl.pages.pagecomponent.Common.SelectApplicableSitePopup;
import com.gsl.reports.ReportLogger;
import com.gsl.utils.Selenium.JavascriptExecutorUtils;
import com.gsl.utils.Selenium.SeleniumUtils;
import com.gsl.utils.Selenium.WaitUtils;
import com.gsl.utils.Selenium.field.Combo;
import com.gsl.utils.Selenium.field.ExtTreePicker;
import com.gsl.utils.Selenium.field.Radio;
import com.gsl.utils.Selenium.field.TextField;
import com.gsl.utils.Selenium.tab.ExtJsTabs;
import org.openqa.selenium.By;

import java.util.List;

/**
 * Page object for Finance -> Setup -> Chart of Accounts -> Add/Edit Ledger modal window.
 * Strict Native UI: uses {@link TextField}, {@link Combo}, {@link Radio}, {@link ExtTreePicker},
 * {@link ExtJsTabs}, and {@link SelectApplicableSitePopup}.
 */
public class LedgerAdd implements VerifiablePage {

    public static final String WINDOW_CONTAINER =
            "//div[contains(@class,'x-window') and not(contains(@class,'x-hidden-offsets')) "
                    + "and not(contains(@class,'x-hide-offsets')) and not(contains(@style,'display: none'))]"
                    + "[.//*[normalize-space()='Add Ledger' or normalize-space()='Edit Ledger']]";

    private static final class Loc {
        private static final By NAME_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + LedgerFieldLabel.NAME.label() + ":')]]/following-sibling::div//input");
        private static final By ABBRE_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + LedgerFieldLabel.ABBREVIATION.label() + "')]]/following-sibling::div//input");
        private static final By GROUP_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + LedgerFieldLabel.GROUP.label() + "')]]/following-sibling::div//input");
        private static final By NATURE_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + LedgerFieldLabel.NATURE.label() + "')]]/following-sibling::div//input");

        // Others
        private static final By CHEQUE_LABEL_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + LedgerFieldLabel.CHEQUE_LABEL.label() + "')]]/following-sibling::div//input");
        private static final By TDS_SOURCE_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + LedgerFieldLabel.TDS_SOURCE.label() + "')]]/following-sibling::div//input");
        private static final By CST_NO_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + LedgerFieldLabel.CENTRAL_SALES_TAX_NO.label() + "')]]/following-sibling::div//input");
        private static final By LST_NO_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + LedgerFieldLabel.LOCAL_SALES_TAX_NO.label() + "')]]/following-sibling::div//input");
        private static final By PAN_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + LedgerFieldLabel.PAN.label() + "')]]/following-sibling::div//input");
        private static final By INTEREST_RATE_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + LedgerFieldLabel.INTEREST_RATE.label() + "')]]/following-sibling::div//input");

        // Communication
        private static final By CONTACT_NAME_INPUT = By.xpath(WINDOW_CONTAINER + "//input[@placeholder='Name']");
        private static final By MOBILE_INPUT = By.xpath(WINDOW_CONTAINER + "//input[@placeholder='Mobile No.']");
        private static final By ADDRESS_INPUT = By.xpath(WINDOW_CONTAINER + "//textarea[@placeholder='Address']");
        private static final By CITY_INPUT = By.xpath(WINDOW_CONTAINER + "//input[@placeholder='City']");
        private static final By STD_CODE_INPUT = By.xpath(WINDOW_CONTAINER + "//input[@placeholder='Std. Code']");
        private static final By DISTRICT_INPUT = By.xpath(WINDOW_CONTAINER + "//input[@placeholder='District']");
        private static final By STATE_INPUT = By.xpath(WINDOW_CONTAINER + "//input[@placeholder='State']");
        private static final By PIN_CODE_INPUT = By.xpath(WINDOW_CONTAINER + "//input[@placeholder='Pin Code']");
        private static final By COUNTRY_INPUT = By.xpath(WINDOW_CONTAINER + "//input[@placeholder='Country']");
        private static final By PHONE1_INPUT = By.xpath(WINDOW_CONTAINER + "//input[@placeholder='Phone No. 1']");
        private static final By PHONE2_INPUT = By.xpath(WINDOW_CONTAINER + "//input[@placeholder='Phone No. 2']");
        private static final By PHONE3_INPUT = By.xpath(WINDOW_CONTAINER + "//input[@placeholder='Phone No. 3']");
        private static final By FAX1_INPUT = By.xpath(WINDOW_CONTAINER + "//input[@placeholder='Fax No. 1']");
        private static final By FAX2_INPUT = By.xpath(WINDOW_CONTAINER + "//input[@placeholder='Fax No. 2']");
        private static final By EMAIL_INPUT = By.xpath(WINDOW_CONTAINER + "//input[@placeholder='Email Id']");
        private static final By WEBSITE_INPUT = By.xpath(WINDOW_CONTAINER + "//input[contains(@placeholder,'http://')]");

        // Applicable Sites & Footer
        private static final By SELECT_SITE_BTN = CommonButton.SELECT_SITE.scopedLocator(WINDOW_CONTAINER);
        private static final By SAVE_BTN = CommonButton.SAVE.scopedLocator(WINDOW_CONTAINER);
        private static final By CLOSE_BTN = CommonButton.CLOSE.scopedLocator(WINDOW_CONTAINER);
    }

    @Override
    public void verifyOnThisPage() {
        if (!SeleniumUtils.isElementPresent(By.xpath(WINDOW_CONTAINER), 10)) {
            throw new IllegalStateException("Expected Add/Edit Ledger modal window to be open, but it was not found.");
        }
        ReportLogger.info(LogCategory.VALIDATION, "Verified on Add/Edit Ledger modal window");
    }

    public LedgerAdd setLedgerName(String name) {
        TextField.set(Loc.NAME_INPUT, LedgerFieldLabel.NAME.label(), name);
        return this;
    }

    public LedgerAdd setAbbreviation(String abbre) {
        TextField.set(Loc.ABBRE_INPUT, LedgerFieldLabel.ABBREVIATION.label(), abbre);
        return this;
    }

    public LedgerAdd selectGroup(String groupName) {
        ExtTreePicker.select(Loc.GROUP_INPUT, LedgerFieldLabel.GROUP.label(), groupName);
        return this;
    }

    public LedgerAdd selectNature(LedgerNatureOption nature) {
        if (nature != null) {
            Combo.select(Loc.NATURE_INPUT, LedgerFieldLabel.NATURE.label(), nature.label());
        }
        return this;
    }

    public LedgerAdd setSubLedgerApplicable(boolean applicable) {
        Radio.selectYesNo(WINDOW_CONTAINER, LedgerFieldLabel.SUB_LEDGER_APPLICABLE.label(), applicable);
        return this;
    }

    public LedgerAdd setSiteApplicable(boolean applicable) {
        Radio.selectYesNo(WINDOW_CONTAINER, LedgerFieldLabel.SITE_APPLICABLE.label(), applicable);
        return this;
    }

    public LedgerAdd setChequeLabel(String val) { TextField.set(Loc.CHEQUE_LABEL_INPUT, LedgerFieldLabel.CHEQUE_LABEL.label(), val); return this; }
    public LedgerAdd selectTdsSource(String val) { Combo.select(Loc.TDS_SOURCE_INPUT, LedgerFieldLabel.TDS_SOURCE.label(), val); return this; }
    public LedgerAdd setCstNo(String val) { TextField.set(Loc.CST_NO_INPUT, LedgerFieldLabel.CENTRAL_SALES_TAX_NO.label(), val); return this; }
    public LedgerAdd setLstNo(String val) { TextField.set(Loc.LST_NO_INPUT, LedgerFieldLabel.LOCAL_SALES_TAX_NO.label(), val); return this; }
    public LedgerAdd setPan(String val) { TextField.set(Loc.PAN_INPUT, LedgerFieldLabel.PAN.label(), val); return this; }
    public LedgerAdd setInterestRate(String val) { TextField.set(Loc.INTEREST_RATE_INPUT, LedgerFieldLabel.INTEREST_RATE.label(), val); return this; }

    public LedgerAdd setContactPerson(String val) { TextField.set(Loc.CONTACT_NAME_INPUT, LedgerFieldLabel.CONTACT_PERSON.label(), val); return this; }
    public LedgerAdd setMobileNo(String val) { TextField.set(Loc.MOBILE_INPUT, "Mobile No.", val); return this; }
    public LedgerAdd setAddress(String val) { TextField.set(Loc.ADDRESS_INPUT, LedgerFieldLabel.ADDRESS.label(), val); return this; }
    public LedgerAdd selectCity(String val) { Combo.select(Loc.CITY_INPUT, "City", val); return this; }
    public LedgerAdd setStdCode(String val) { TextField.set(Loc.STD_CODE_INPUT, "Std. Code", val); return this; }
    public LedgerAdd setDistrict(String val) { TextField.set(Loc.DISTRICT_INPUT, "District", val); return this; }
    public LedgerAdd setState(String val) { TextField.set(Loc.STATE_INPUT, "State", val); return this; }
    public LedgerAdd setPinCode(String val) { TextField.set(Loc.PIN_CODE_INPUT, "Pin Code", val); return this; }
    public LedgerAdd setCountry(String val) { TextField.set(Loc.COUNTRY_INPUT, "Country", val); return this; }
    public LedgerAdd setPhoneNo1(String val) { TextField.set(Loc.PHONE1_INPUT, "Phone No. 1", val); return this; }
    public LedgerAdd setPhoneNo2(String val) { TextField.set(Loc.PHONE2_INPUT, "Phone No. 2", val); return this; }
    public LedgerAdd setPhoneNo3(String val) { TextField.set(Loc.PHONE3_INPUT, "Phone No. 3", val); return this; }
    public LedgerAdd setFaxNo1(String val) { TextField.set(Loc.FAX1_INPUT, "Fax No. 1", val); return this; }
    public LedgerAdd setFaxNo2(String val) { TextField.set(Loc.FAX2_INPUT, "Fax No. 2", val); return this; }
    public LedgerAdd setEmail(String val) { TextField.set(Loc.EMAIL_INPUT, LedgerFieldLabel.EMAIL.label(), val); return this; }
    public LedgerAdd setWebsite(String val) { TextField.set(Loc.WEBSITE_INPUT, LedgerFieldLabel.WEBSITE.label(), val); return this; }

    public LedgerAdd switchToApplicableSitesTab() {
        ExtJsTabs.select(WINDOW_CONTAINER, LedgerFieldLabel.TAB_APPLICABLE_SITES.label());
        return this;
    }

    public LedgerAdd assignApplicableSites(List<String> siteNames) {
        if (siteNames == null || siteNames.isEmpty()) {
            return this;
        }
        switchToApplicableSitesTab();
        SeleniumUtils.click(Loc.SELECT_SITE_BTN, WaitType.CLICKABLE, CommonButton.SELECT_SITE.label(), LogCategory.UI_ACTION);
        WaitUtils.waitForExtMask("Open Select Applicable Site");
        JavascriptExecutorUtils.waitForExtJS();
        SelectApplicableSitePopup.selectAndPopulate(siteNames);
        return this;
    }

    public void clickSave() {
        SeleniumUtils.click(Loc.SAVE_BTN, WaitType.CLICKABLE, CommonButton.SAVE.label() + " Ledger", LogCategory.UI_ACTION);
        WaitUtils.waitForExtMask("Save Ledger");
        JavascriptExecutorUtils.waitForExtJS();
    }

    public DocumentMessageBox clickClose() {
        SeleniumUtils.click(Loc.CLOSE_BTN, WaitType.CLICKABLE, CommonButton.CLOSE.label() + " Ledger", LogCategory.UI_ACTION);
        WaitUtils.waitForExtMask("Close Ledger");
        return new DocumentMessageBox();
    }
}
