package com.gsl.validation.ui.master;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerFooterBase;
import com.gsl.utils.ui.FieldStyleSpec;
import com.gsl.validation.ui.UiElementType;
import org.openqa.selenium.By;

import java.util.List;

/**
 * UI data specification for Vendor Master Add/Edit window (Procurement -> Setup -> Vendor).
 * Declares locators, tabs, header fields, conditional panels, and footer buttons.
 * Holds NO validation logic or ordering (delegated to {@link SubLedgerUiValidationStage}).
 */
public final class VendorUiSpec implements SubLedgerUiSpec {

    private static final String WC = SubLedgerFooterBase.WINDOW_CONTAINER;

    private static final VendorUiSpec INSTANCE = new VendorUiSpec();

    public static VendorUiSpec get() {
        return INSTANCE;
    }

    private VendorUiSpec() {}

    @Override
    public SubLedgerDomain domain() {
        return SubLedgerDomain.VENDOR;
    }

    @Override
    public By windowTitleLocator() {
        return By.xpath(WC + "//div[contains(@class,'x-window-header')]//*[contains(@class,'x-window-header-text')"
                + " or contains(@class,'x-title-text') or contains(text(),'Vendor')]");
    }

    @Override
    public List<TabSpec> tabs() {
        return List.of(
                new TabSpec("GENERAL", com.gsl.enums.SubLedgerTab.GENERAL.label(),
                        By.xpath(WC + "//span[normalize-space()='" + com.gsl.enums.SubLedgerTab.GENERAL.label() + "' and contains(@class,'x-tab-inner')]"),
                        List.of(
                                new SubTabSpec("BILLING_DETAILS", com.gsl.pages.enums.master.SubLedgerSectionTitle.BILLING_DETAILS.label(),
                                        By.xpath(WC + "//span[normalize-space()='" + com.gsl.pages.enums.master.SubLedgerSectionTitle.BILLING_DETAILS.label() + "' and contains(@class,'x-tab-inner')]")),
                                new SubTabSpec("SHIPPING_DETAILS", com.gsl.pages.enums.master.SubLedgerSectionTitle.SHIPPING_DETAILS.label(),
                                        By.xpath(WC + "//span[normalize-space()='" + com.gsl.pages.enums.master.SubLedgerSectionTitle.SHIPPING_DETAILS.label() + "' and contains(@class,'x-tab-inner')]"))
                        )),
                new TabSpec("PROCUREMENT", com.gsl.enums.SubLedgerTab.PROCUREMENT.label(),
                        By.xpath(WC + "//span[normalize-space()='" + com.gsl.enums.SubLedgerTab.PROCUREMENT.label() + "' and contains(@class,'x-tab-inner')]")),
                new TabSpec("SALES", com.gsl.enums.SubLedgerTab.SALES.label(),
                        By.xpath(WC + "//span[normalize-space()='" + com.gsl.enums.SubLedgerTab.SALES.label() + "' and contains(@class,'x-tab-inner')]")),
                new TabSpec("FINANCE", com.gsl.enums.SubLedgerTab.FINANCE.label(),
                        By.xpath(WC + "//span[normalize-space()='" + com.gsl.enums.SubLedgerTab.FINANCE.label() + "' and contains(@class,'x-tab-inner')]"),
                        List.of(
                                new SubTabSpec("STATUTORY", com.gsl.enums.FinanceSubTab.STATUTORY.label(),
                                        By.xpath(WC + "//span[normalize-space()='" + com.gsl.enums.FinanceSubTab.STATUTORY.label() + "' and contains(@class,'x-tab-inner')]")),
                                new SubTabSpec("LEDGERS", com.gsl.enums.FinanceSubTab.LEDGERS.label(),
                                        By.xpath(WC + "//span[normalize-space()='" + com.gsl.enums.FinanceSubTab.LEDGERS.label() + "' and contains(@class,'x-tab-inner')]")),
                                new SubTabSpec("GENERAL_LEDGER", com.gsl.enums.FinanceSubTab.GENERAL_LEDGER.label(),
                                        By.xpath(WC + "//span[normalize-space()='" + com.gsl.enums.FinanceSubTab.GENERAL_LEDGER.label() + "' and contains(@class,'x-tab-inner')]")),
                                new SubTabSpec("TDS", com.gsl.enums.FinanceSubTab.TDS.label(),
                                        By.xpath(WC + "//span[normalize-space()='" + com.gsl.enums.FinanceSubTab.TDS.label() + "' and contains(@class,'x-tab-inner')]"))
                        )),
                new TabSpec("PRODUCTION", com.gsl.enums.SubLedgerTab.PRODUCTION.label(),
                        By.xpath(WC + "//span[normalize-space()='" + com.gsl.enums.SubLedgerTab.PRODUCTION.label() + "' and contains(@class,'x-tab-inner')]")),
                new TabSpec("UDF", com.gsl.enums.SubLedgerTab.USER_DEFINED_FIELDS.label(),
                        By.xpath(WC + "//span[normalize-space()='" + com.gsl.enums.SubLedgerTab.USER_DEFINED_FIELDS.label() + "' and contains(@class,'x-tab-inner')]"))
        );
    }

    @Override
    public List<FieldSpec> headerFields() {
        return List.of(
                new FieldSpec(
                        "HEADER_ID",
                        "Vendor ID:",
                        By.xpath(WC + "//label[.//span[contains(normalize-space(),'Vendor ID')]]//span[contains(@class,'x-form-item-label-text')]"),
                        By.xpath(WC + "//label[.//span[contains(normalize-space(),'Vendor ID')]]//span[contains(@style,'red') or contains(text(),'*')]"),
                        By.xpath(WC + "//label[.//span[contains(normalize-space(),'Vendor ID')]]/following-sibling::div//input"),
                        FieldStyleSpec.TEXT_INPUT,
                        UiElementType.TEXT_FIELD,
                        true
                ),
                new FieldSpec(
                        "HEADER_NAME",
                        "Name:",
                        By.xpath(WC + "//label[.//span[contains(normalize-space(),'Name:') and not(contains(normalize-space(),'Class')) and not(contains(normalize-space(),'Transporter')) and not(contains(normalize-space(),'Bank')) and not(contains(normalize-space(),'Contact'))]]//span[contains(@class,'x-form-item-label-text')]"),
                        By.xpath(WC + "//label[.//span[contains(normalize-space(),'Name:') and not(contains(normalize-space(),'Class')) and not(contains(normalize-space(),'Transporter')) and not(contains(normalize-space(),'Bank')) and not(contains(normalize-space(),'Contact'))]]//span[contains(@style,'red') or contains(text(),'*')]"),
                        By.xpath(WC + "//label[.//span[contains(normalize-space(),'Name:') and not(contains(normalize-space(),'Class')) and not(contains(normalize-space(),'Transporter')) and not(contains(normalize-space(),'Bank')) and not(contains(normalize-space(),'Contact'))]]/following-sibling::div//input"),
                        FieldStyleSpec.TEXT_INPUT,
                        UiElementType.TEXT_FIELD,
                        true
                ),
                new FieldSpec(
                        "HEADER_ALIAS",
                        "Alias:",
                        By.xpath(WC + "//label[.//span[contains(normalize-space(),'Alias')]]//span[contains(@class,'x-form-item-label-text')]"),
                        null,
                        By.xpath(WC + "//label[.//span[contains(normalize-space(),'Alias')]]/following-sibling::div//input"),
                        FieldStyleSpec.TEXT_INPUT,
                        UiElementType.TEXT_FIELD,
                        false
                )
        );
    }

    @Override
    public By saveButtonLocator() {
        return SubLedgerFooterBase.Loc.SAVE_BUTTON;
    }

    @Override
    public By closeButtonLocator() {
        return SubLedgerFooterBase.Loc.CLOSE_BUTTON;
    }
}
