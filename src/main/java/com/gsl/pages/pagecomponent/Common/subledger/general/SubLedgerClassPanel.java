package com.gsl.pages.pagecomponent.Common.subledger.general;

import com.gsl.enums.LogCategory;
import com.gsl.enums.WaitType;
import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerFooterBase;
import com.gsl.utils.Selenium.JavascriptExecutorUtils;
import com.gsl.utils.Selenium.SeleniumUtils;
import com.gsl.utils.Selenium.field.Combo;
import com.gsl.utils.Selenium.field.LabeledFieldLocator;
import com.gsl.utils.Selenium.field.Radio;
import com.gsl.utils.Selenium.field.TextField;
import org.openqa.selenium.By;

/**
 * Common sub-component for the "Class & General Settings" fieldset inside the
 * Sub-Ledger General tab:
 * Class Name, AR Ledger, Transporter Name, Remarks.
 */
public class SubLedgerClassPanel {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    private final ClassificationPanel classificationPanel = new ClassificationPanel();

    private static final class Loc {
        private static final By CLASS_NAME_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.CLASS_NAME.label() + "')]]/following-sibling::div//input");
        private static final By AR_LEDGER_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.AR_LEDGER.label() + "') or contains(normalize-space(),'AR/AP Ledger') or contains(normalize-space(),'Ledger')]]/following-sibling::div//input");
        private static final By TRANSPORTER_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.TRANSPORTER_NAME.label() + "')]]/following-sibling::div//input");
        private static final By MODE_OF_OPERATIONS_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.MODE_OF_OPERATIONS.label() + "')]]/following-sibling::div//input");
        private static final By CHEQUE_LABEL_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.CHEQUE_LABEL.label() + "')]]/following-sibling::div//input");
        private static final By PAN_YES_RADIO = LabeledFieldLocator.radioFor(WINDOW_CONTAINER, SubLedgerFieldLabel.PAN_AVAILABLE.label(), "Yes");
        private static final By PAN_NO_RADIO = LabeledFieldLocator.radioFor(WINDOW_CONTAINER, SubLedgerFieldLabel.PAN_AVAILABLE.label(), "No");
        private static final By PAN_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'PAN') and not(contains(normalize-space(),'Available'))]]/following-sibling::div//input");
        private static final By MARKETPLACE_CHANNEL_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.MARKETPLACE_CHANNEL_CODE.label() + "')]]/following-sibling::div//input");
        private static final By GST_CATEGORY_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.GST_CATEGORY.label() + "')]]/following-sibling::div//input");
        private static final By GSTIN_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.GST_IDENTIFICATION_NO.label() + "') or contains(normalize-space(),'GSTIN')]]/following-sibling::div//input");
        private static final By GST_STATE_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.GST_STATE.label() + "')]]/following-sibling::div//input");
        private static final By REMARKS_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.REMARKS.label() + "')]]/following-sibling::div//input | "
                + WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.REMARKS.label() + "')]]/following-sibling::div//textarea");
    }

    public ClassificationPanel classification() {
        return classificationPanel;
    }

    public SubLedgerClassPanel selectClassName(String className) {
        classificationPanel.selectClassName(className);
        JavascriptExecutorUtils.waitForExtJS();
        return this;
    }

    public SubLedgerClassPanel selectArLedger(String arLedger) {
        classificationPanel.selectArLedger(arLedger);
        return this;
    }

    public SubLedgerClassPanel selectArApLedger(String arApLedger) {
        return selectArLedger(arApLedger);
    }

    public SubLedgerClassPanel selectTransporter(String transporter) {
        classificationPanel.selectTransporter(transporter);
        return this;
    }

    public SubLedgerClassPanel setIsMarketplace(boolean isMarketplace) {
        Radio.selectYesNo(WINDOW_CONTAINER, "Is Marketplace", isMarketplace);
        return this;
    }

    public SubLedgerClassPanel setRecalculateTax(boolean recalculateTax) {
        Radio.selectYesNo(WINDOW_CONTAINER, "Recalculate Tax", recalculateTax);
        return this;
    }

    public SubLedgerClassPanel setAllowAutoGstDocNumber(boolean allow) {
        Radio.selectYesNo(WINDOW_CONTAINER, "generate auto GST doc number", allow);
        return this;
    }

    public SubLedgerClassPanel setChequeLabel(String chequeLabel) {
        setInput(Loc.CHEQUE_LABEL_INPUT, "Cheque Label", chequeLabel);
        return this;
    }

    public SubLedgerClassPanel setPanDetails(boolean available, String panNo) {
        if (SeleniumUtils.isElementPresent(Loc.PAN_YES_RADIO, 1)) {
            SeleniumUtils.click(available ? Loc.PAN_YES_RADIO : Loc.PAN_NO_RADIO, WaitType.CLICKABLE,
                    "PAN Available: " + (available ? "Yes" : "No"), LogCategory.UI_ACTION);
        }
        if (available && panNo != null && !panNo.isBlank()) {
            setInput(Loc.PAN_INPUT, "PAN No", panNo);
        }
        return this;
    }

    public SubLedgerClassPanel setMarketplaceChannelCode(String channelCode) {
        setInput(Loc.MARKETPLACE_CHANNEL_INPUT, "Marketplace Channel Code", channelCode);
        return this;
    }

    public SubLedgerClassPanel selectModeOfOperations(String mode) {
        setCombo(Loc.MODE_OF_OPERATIONS_INPUT, "Mode of Operations:", mode);
        return this;
    }

    public SubLedgerClassPanel selectGstCategory(String gstCategory) {
        setCombo(Loc.GST_CATEGORY_INPUT, "GST Category", gstCategory);
        return this;
    }

    public SubLedgerClassPanel setGstin(String gstin) {
        setInput(Loc.GSTIN_INPUT, "GSTIN", gstin);
        return this;
    }

    public SubLedgerClassPanel selectGstState(String state) {
        setCombo(Loc.GST_STATE_INPUT, "GST State", state);
        return this;
    }

    public SubLedgerClassPanel setRemarks(String remarks) {
        classificationPanel.setRemarks(remarks);
        return this;
    }

    private void setCombo(By locator, String fieldLabel, String value) {
        Combo.select(locator, fieldLabel, value);
    }

    private void setInput(By locator, String label, String value) {
        TextField.set(locator, label, value);
    }
}
