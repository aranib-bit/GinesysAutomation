package com.gsl.pages.pagecomponent.Common.subledger.general;

import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerFooterBase;
import com.gsl.utils.Selenium.field.Combo;
import com.gsl.utils.Selenium.field.LabeledFieldLocator;
import com.gsl.utils.Selenium.field.TextField;
import org.openqa.selenium.By;

/**
 * Common sub-component for the "Information" fieldset inside the Sub-Ledger General tab:
 * Company Type, Industry Type, Product Type, Brand Name, Director / Owner Name.
 */
public class SubLedgerGeneralInformationPanel {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    private static final class Loc {
        private static final By COMPANY_TYPE_INPUT = LabeledFieldLocator.inputFor(WINDOW_CONTAINER, SubLedgerFieldLabel.COMPANY_TYPE.label());
        private static final By INDUSTRY_TYPE_INPUT = LabeledFieldLocator.inputFor(WINDOW_CONTAINER, SubLedgerFieldLabel.INDUSTRY_TYPE.label());
        private static final By PRODUCT_TYPE_INPUT = LabeledFieldLocator.inputFor(WINDOW_CONTAINER, SubLedgerFieldLabel.PRODUCT_TYPE.label());
        private static final By BRAND_NAME_INPUT = LabeledFieldLocator.inputFor(WINDOW_CONTAINER, SubLedgerFieldLabel.BRAND_NAME.label());
        private static final By OWNER_NAME_INPUT = LabeledFieldLocator.inputFor(WINDOW_CONTAINER, SubLedgerFieldLabel.DIRECTOR_OWNER_NAME.label());
    }

    public SubLedgerGeneralInformationPanel selectCompanyType(String companyType) {
        setCombo(Loc.COMPANY_TYPE_INPUT, SubLedgerFieldLabel.COMPANY_TYPE.label(), companyType);
        return this;
    }

    public SubLedgerGeneralInformationPanel selectIndustryType(String industryType) {
        setCombo(Loc.INDUSTRY_TYPE_INPUT, SubLedgerFieldLabel.INDUSTRY_TYPE.label(), industryType);
        return this;
    }

    public SubLedgerGeneralInformationPanel setProductType(String productType) {
        setInput(Loc.PRODUCT_TYPE_INPUT, SubLedgerFieldLabel.PRODUCT_TYPE.label(), productType);
        return this;
    }

    public SubLedgerGeneralInformationPanel setBrandName(String brandName) {
        setInput(Loc.BRAND_NAME_INPUT, SubLedgerFieldLabel.BRAND_NAME.label(), brandName);
        return this;
    }

    public SubLedgerGeneralInformationPanel setDirectorOwnerName(String ownerName) {
        setInput(Loc.OWNER_NAME_INPUT, SubLedgerFieldLabel.DIRECTOR_OWNER_NAME.label(), ownerName);
        return this;
    }

    private void setCombo(By locator, String fieldLabel, String value) {
        Combo.select(locator, fieldLabel, value);
    }

    private void setInput(By locator, String label, String value) {
        TextField.set(locator, label, value);
    }
}
