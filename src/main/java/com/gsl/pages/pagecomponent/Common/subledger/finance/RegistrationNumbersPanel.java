package com.gsl.pages.pagecomponent.Common.subledger.finance;

import com.gsl.enums.LogCategory;
import com.gsl.enums.WaitType;
import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerFooterBase;
import com.gsl.utils.Selenium.SeleniumUtils;
import com.gsl.utils.Selenium.field.Combo;
import com.gsl.utils.Selenium.field.LabeledFieldLocator;
import com.gsl.utils.Selenium.field.TextField;
import org.openqa.selenium.By;

/**
 * Statutory registration numbers panel (PAN, CIN, GST Category, GSTIN, GST State).
 *
 * <p>Reference: {@code docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md} section 3.
 */
public class RegistrationNumbersPanel {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    private static final class Loc {
        private static final By PAN_YES_RADIO = LabeledFieldLocator.radioFor(WINDOW_CONTAINER, SubLedgerFieldLabel.PAN_AVAILABLE.label(), "Yes");
        private static final By PAN_NO_RADIO = LabeledFieldLocator.radioFor(WINDOW_CONTAINER, SubLedgerFieldLabel.PAN_AVAILABLE.label(), "No");
        private static final By PAN_NO_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.PAN_NO.label() + "') and not(contains(normalize-space(),'Available'))]]/following-sibling::div//input");
        private static final By CIN_NO_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.CIN_NO.label() + "')]]/following-sibling::div//input");
        private static final By GST_CATEGORY_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.GST_CATEGORY.label() + "')]]/following-sibling::div//input");
        private static final By GSTIN_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.GST_IDENTIFICATION_NO.label() + "') or contains(normalize-space(),'GSTIN')]]/following-sibling::div//input[not(contains(@placeholder,'" + SubLedgerFieldLabel.DATED.label() + "'))]");
        private static final By GSTIN_DATED_INPUT = By.xpath(WINDOW_CONTAINER
                + "//div[contains(@class,'x-field') and .//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.GST_IDENTIFICATION_NO.label() + "')]]]/following-sibling::div//input[contains(@placeholder,'" + SubLedgerFieldLabel.DATED.label() + "')]");
        private static final By GST_STATE_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.GST_STATE.label() + "')]]/following-sibling::div//input");
        private static final By TAXPAYER_TYPE_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.TAXPAYER_TYPE.label() + "')]]/following-sibling::div//input");
        private static final By GSTIN_STATUS_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.GSTIN_STATUS.label() + "')]]/following-sibling::div//input");
        private static final By VERIFIED_ON_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.GSTIN_VERIFIED_ON.label() + "')]]/following-sibling::div//input");
        private static final By TRANSPORTER_ID_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.TRANSPORTER_ID.label() + "')]]/following-sibling::div//input");
        private static final By VAT_NO_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.VAT_NO.label() + "')]]/following-sibling::div//input[not(contains(@placeholder,'" + SubLedgerFieldLabel.DATED.label() + "'))]");
        private static final By VAT_DATED_INPUT = By.xpath(WINDOW_CONTAINER
                + "//div[contains(@class,'x-field') and .//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.VAT_NO.label() + "')]]]/following-sibling::div//input[contains(@placeholder,'" + SubLedgerFieldLabel.DATED.label() + "')]");
        private static final By CST_NO_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.CST_NO.label() + "')]]/following-sibling::div//input[not(contains(@placeholder,'" + SubLedgerFieldLabel.DATED.label() + "'))]");
        private static final By CST_DATED_INPUT = By.xpath(WINDOW_CONTAINER
                + "//div[contains(@class,'x-field') and .//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.CST_NO.label() + "')]]]/following-sibling::div//input[contains(@placeholder,'" + SubLedgerFieldLabel.DATED.label() + "')]");
        private static final By EXCISE_NO_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.EXCISE_NO.label() + "')]]/following-sibling::div//input[not(contains(@placeholder,'" + SubLedgerFieldLabel.DATED.label() + "'))]");
        private static final By EXCISE_DATED_INPUT = By.xpath(WINDOW_CONTAINER
                + "//div[contains(@class,'x-field') and .//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.EXCISE_NO.label() + "')]]]/following-sibling::div//input[contains(@placeholder,'" + SubLedgerFieldLabel.DATED.label() + "')]");
        private static final By SERVICE_TAX_NO_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.SERVICE_TAX_NO.label() + "')]]/following-sibling::div//input[not(contains(@placeholder,'" + SubLedgerFieldLabel.DATED.label() + "'))]");
        private static final By SERVICE_TAX_DATED_INPUT = By.xpath(WINDOW_CONTAINER
                + "//div[contains(@class,'x-field') and .//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.SERVICE_TAX_NO.label() + "')]]]/following-sibling::div//input[contains(@placeholder,'" + SubLedgerFieldLabel.DATED.label() + "')]");
        private static final By SERVICE_TAX_CAT_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.SERVICE_TAX_CATEGORY.label() + "')]]/following-sibling::div//input");
        private static final By SSI_NO_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.SSI_NO.label() + "')]]/following-sibling::div//input");
        private static final By MICRO_SMALL_ESTD_NO_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.MICRO_SMALL_ESTD_NO.label() + "')]]/following-sibling::div//input");
    }

    public RegistrationNumbersPanel setPanDetails(boolean available, String panNo) {
        By radioLocator = available ? Loc.PAN_YES_RADIO : Loc.PAN_NO_RADIO;
        if (SeleniumUtils.isElementPresent(radioLocator, 1)) {
            SeleniumUtils.click(radioLocator, WaitType.CLICKABLE,
                    "PAN Available: " + (available ? "Yes" : "No"), LogCategory.UI_ACTION);
        }
        if (available && panNo != null && !panNo.isBlank()) {
            TextField.set(Loc.PAN_NO_INPUT, SubLedgerFieldLabel.PAN_NO.label(), panNo);
        }
        return this;
    }

    public RegistrationNumbersPanel selectGstCategory(String gstCategory) {
        Combo.select(Loc.GST_CATEGORY_INPUT, SubLedgerFieldLabel.GST_CATEGORY.label(), gstCategory);
        return this;
    }

    public RegistrationNumbersPanel setGstin(String gstin) {
        TextField.set(Loc.GSTIN_INPUT, SubLedgerFieldLabel.GST_IDENTIFICATION_NO.label(), gstin);
        return this;
    }

    public RegistrationNumbersPanel selectGstState(String state) {
        Combo.select(Loc.GST_STATE_INPUT, SubLedgerFieldLabel.GST_STATE.label(), state);
        return this;
    }

    public RegistrationNumbersPanel setCinNo(String cinNo) {
        TextField.set(Loc.CIN_NO_INPUT, SubLedgerFieldLabel.CIN_NO.label(), cinNo);
        return this;
    }

    public RegistrationNumbersPanel selectTaxpayerType(String type) {
        if (type != null && !type.isBlank()) {
            Combo.select(Loc.TAXPAYER_TYPE_INPUT, SubLedgerFieldLabel.TAXPAYER_TYPE.label(), type);
        }
        return this;
    }

    public RegistrationNumbersPanel selectGstinStatus(String status) {
        if (status != null && !status.isBlank()) {
            Combo.select(Loc.GSTIN_STATUS_INPUT, SubLedgerFieldLabel.GSTIN_STATUS.label(), status);
        }
        return this;
    }

    public RegistrationNumbersPanel setGstinVerifiedOn(String date) {
        if (date != null && !date.isBlank()) {
            TextField.set(Loc.VERIFIED_ON_INPUT, SubLedgerFieldLabel.GSTIN_VERIFIED_ON.label(), date);
        }
        return this;
    }

    public RegistrationNumbersPanel setTransporterId(String id) {
        if (id != null && !id.isBlank()) {
            TextField.set(Loc.TRANSPORTER_ID_INPUT, SubLedgerFieldLabel.TRANSPORTER_ID.label(), id);
        }
        return this;
    }

    public RegistrationNumbersPanel setVatNo(String vatNo) {
        if (vatNo != null && !vatNo.isBlank()) {
            TextField.set(Loc.VAT_NO_INPUT, SubLedgerFieldLabel.VAT_NO.label(), vatNo);
        }
        return this;
    }

    public RegistrationNumbersPanel setCstNo(String cstNo) {
        if (cstNo != null && !cstNo.isBlank()) {
            TextField.set(Loc.CST_NO_INPUT, SubLedgerFieldLabel.CST_NO.label(), cstNo);
        }
        return this;
    }

    public RegistrationNumbersPanel setExciseNo(String exciseNo) {
        if (exciseNo != null && !exciseNo.isBlank()) {
            TextField.set(Loc.EXCISE_NO_INPUT, SubLedgerFieldLabel.EXCISE_NO.label(), exciseNo);
        }
        return this;
    }

    public RegistrationNumbersPanel setServiceTaxNo(String serviceTaxNo) {
        if (serviceTaxNo != null && !serviceTaxNo.isBlank()) {
            TextField.set(Loc.SERVICE_TAX_NO_INPUT, SubLedgerFieldLabel.SERVICE_TAX_NO.label(), serviceTaxNo);
        }
        return this;
    }

    public RegistrationNumbersPanel setServiceTaxCategory(String category) {
        if (category != null && !category.isBlank()) {
            TextField.set(Loc.SERVICE_TAX_CAT_INPUT, SubLedgerFieldLabel.SERVICE_TAX_CATEGORY.label(), category);
        }
        return this;
    }

    public RegistrationNumbersPanel selectServiceTaxCategory(String category) {
        return setServiceTaxCategory(category);
    }

    public RegistrationNumbersPanel setSsiNo(String ssiNo) {
        if (ssiNo != null && !ssiNo.isBlank()) {
            TextField.set(Loc.SSI_NO_INPUT, SubLedgerFieldLabel.SSI_NO.label(), ssiNo);
        }
        return this;
    }

    public RegistrationNumbersPanel setGstinDate(String date) {
        if (date != null && !date.isBlank()) {
            TextField.set(Loc.GSTIN_DATED_INPUT, SubLedgerFieldLabel.GST_IDENTIFICATION_NO.label() + " " + SubLedgerFieldLabel.DATED.label(), date);
        }
        return this;
    }

    public RegistrationNumbersPanel setVatDate(String date) {
        if (date != null && !date.isBlank()) {
            TextField.set(Loc.VAT_DATED_INPUT, SubLedgerFieldLabel.VAT_NO.label() + " " + SubLedgerFieldLabel.DATED.label(), date);
        }
        return this;
    }

    public RegistrationNumbersPanel setCstDate(String date) {
        if (date != null && !date.isBlank()) {
            TextField.set(Loc.CST_DATED_INPUT, SubLedgerFieldLabel.CST_NO.label() + " " + SubLedgerFieldLabel.DATED.label(), date);
        }
        return this;
    }

    public RegistrationNumbersPanel setExciseDate(String date) {
        if (date != null && !date.isBlank()) {
            TextField.set(Loc.EXCISE_DATED_INPUT, SubLedgerFieldLabel.EXCISE_NO.label() + " " + SubLedgerFieldLabel.DATED.label(), date);
        }
        return this;
    }

    public RegistrationNumbersPanel setServiceTaxDate(String date) {
        if (date != null && !date.isBlank()) {
            TextField.set(Loc.SERVICE_TAX_DATED_INPUT, SubLedgerFieldLabel.SERVICE_TAX_NO.label() + " " + SubLedgerFieldLabel.DATED.label(), date);
        }
        return this;
    }

    public RegistrationNumbersPanel setMicroSmallEstdNo(String estdNo) {
        if (estdNo != null && !estdNo.isBlank()) {
            TextField.set(Loc.MICRO_SMALL_ESTD_NO_INPUT, SubLedgerFieldLabel.MICRO_SMALL_ESTD_NO.label(), estdNo);
        }
        return this;
    }
}
