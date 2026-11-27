package com.gsl.validation.ui.master;

import com.gsl.enums.FinanceSubTab;
import com.gsl.enums.SubLedgerDomain;
import com.gsl.enums.SubLedgerTab;
import com.gsl.pages.enums.master.SubLedgerSectionTitle;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerFooterBase;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerLayout;
import com.gsl.utils.ui.FieldStyleSpec;
import com.gsl.validation.ui.UiElementType;
import org.openqa.selenium.By;

import java.util.ArrayList;
import java.util.List;

/**
 * Parameterized {@link SubLedgerUiSpec} driven by {@link SubLedgerDomain} and {@link SubLedgerLayout}.
 * Eliminates per-master duplicate UI spec classes for Customer, Channel, Sub Ledger - Others, and Employees.
 */
public final class GenericSubLedgerUiSpec implements SubLedgerUiSpec {

    private static final String WC = SubLedgerFooterBase.WINDOW_CONTAINER;

    private final SubLedgerDomain domain;

    public GenericSubLedgerUiSpec(SubLedgerDomain domain) {
        this.domain = domain;
    }

    @Override
    public SubLedgerDomain domain() {
        return domain;
    }

    @Override
    public By windowTitleLocator() {
        return By.xpath(WC + "//div[contains(@class,'x-window-header')]//*[contains(@class,'x-window-header-text')"
                + " or contains(@class,'x-title-text') or contains(text(),'" + domain.getDisplayName() + "')]");
    }

    @Override
    public List<TabSpec> tabs() {
        SubLedgerLayout layout = domain.layout();
        List<TabSpec> result = new ArrayList<>();

        if (layout.hasTab(SubLedgerTab.GENERAL)) {
            List<SubTabSpec> genSubTabs = new ArrayList<>();
            if (domain == SubLedgerDomain.SUB_LEDGER_OTHER || domain == SubLedgerDomain.SUB_LEDGER_EMPLOYEE) {
                genSubTabs.add(new SubTabSpec("BILLING_DETAILS", SubLedgerSectionTitle.BILLING_DETAILS.label(),
                        By.xpath(WC + "//span[normalize-space()='" + SubLedgerSectionTitle.BILLING_DETAILS.label() + "' and contains(@class,'x-tab-inner')]")));
                genSubTabs.add(new SubTabSpec("SHIPPING_DETAILS", SubLedgerSectionTitle.SHIPPING_DETAILS.label(),
                        By.xpath(WC + "//span[normalize-space()='" + SubLedgerSectionTitle.SHIPPING_DETAILS.label() + "' and contains(@class,'x-tab-inner')]")));
            }
            result.add(new TabSpec("GENERAL", SubLedgerTab.GENERAL.label(),
                    By.xpath(WC + "//span[normalize-space()='" + SubLedgerTab.GENERAL.label() + "' and contains(@class,'x-tab-inner')]"),
                    genSubTabs));
        }

        if (layout.hasTab(SubLedgerTab.SALES)) {
            result.add(new TabSpec("SALES", SubLedgerTab.SALES.label(),
                    By.xpath(WC + "//span[normalize-space()='" + SubLedgerTab.SALES.label() + "' and contains(@class,'x-tab-inner')]")));
        }

        if (layout.hasTab(SubLedgerTab.FINANCE)) {
            List<SubTabSpec> finSubTabs = new ArrayList<>();
            if (layout.hasFinanceSubTab(FinanceSubTab.STATUTORY)) {
                finSubTabs.add(new SubTabSpec("STATUTORY", FinanceSubTab.STATUTORY.label(),
                        By.xpath(WC + "//span[normalize-space()='" + FinanceSubTab.STATUTORY.label() + "' and contains(@class,'x-tab-inner')]")));
            }
            if (layout.hasFinanceSubTab(FinanceSubTab.LEDGERS)) {
                String ledgerLabel = domain == SubLedgerDomain.CHANNEL ? "Ledger" : FinanceSubTab.LEDGERS.label();
                finSubTabs.add(new SubTabSpec("LEDGERS", ledgerLabel,
                        By.xpath(WC + "//span[normalize-space()='" + ledgerLabel + "' and contains(@class,'x-tab-inner')]")));
            }
            if (layout.hasFinanceSubTab(FinanceSubTab.GENERAL_LEDGER)) {
                finSubTabs.add(new SubTabSpec("GENERAL_LEDGER", FinanceSubTab.GENERAL_LEDGER.label(),
                        By.xpath(WC + "//span[normalize-space()='" + FinanceSubTab.GENERAL_LEDGER.label() + "' and contains(@class,'x-tab-inner')]")));
            }
            if (layout.hasFinanceSubTab(FinanceSubTab.TDS)) {
                finSubTabs.add(new SubTabSpec("TDS", FinanceSubTab.TDS.label(),
                        By.xpath(WC + "//span[normalize-space()='" + FinanceSubTab.TDS.label() + "' and contains(@class,'x-tab-inner')]")));
            }
            result.add(new TabSpec("FINANCE", SubLedgerTab.FINANCE.label(),
                    By.xpath(WC + "//span[normalize-space()='" + SubLedgerTab.FINANCE.label() + "' and contains(@class,'x-tab-inner')]"),
                    finSubTabs));
        }

        if (layout.hasTab(SubLedgerTab.USER_DEFINED_FIELDS)) {
            result.add(new TabSpec("UDF", SubLedgerTab.USER_DEFINED_FIELDS.label(),
                    By.xpath(WC + "//span[normalize-space()='" + SubLedgerTab.USER_DEFINED_FIELDS.label() + "' and contains(@class,'x-tab-inner')]")));
        }

        return result;
    }

    @Override
    public List<FieldSpec> headerFields() {
        String idLabel = domain.getIdFieldLabel();
        String nameLabel = domain.getNameFieldLabel();
        return List.of(
                new FieldSpec(
                        "HEADER_ID",
                        idLabel + ":",
                        By.xpath(WC + "//label[.//span[contains(normalize-space(),'" + idLabel + "')]]//span[contains(@class,'x-form-item-label-text')]"),
                        By.xpath(WC + "//label[.//span[contains(normalize-space(),'" + idLabel + "')]]//span[contains(@style,'red') or contains(text(),'*')]"),
                        By.xpath(WC + "//label[.//span[contains(normalize-space(),'" + idLabel + "')]]/following-sibling::div//input"),
                        FieldStyleSpec.TEXT_INPUT,
                        UiElementType.TEXT_FIELD,
                        true
                ),
                new FieldSpec(
                        "HEADER_NAME",
                        nameLabel + ":",
                        By.xpath(WC + "//label[.//span[contains(normalize-space(),'" + nameLabel + ":') and not(contains(normalize-space(),'Class')) and not(contains(normalize-space(),'Transporter')) and not(contains(normalize-space(),'Bank')) and not(contains(normalize-space(),'Contact'))]]//span[contains(@class,'x-form-item-label-text')]"),
                        By.xpath(WC + "//label[.//span[contains(normalize-space(),'" + nameLabel + ":') and not(contains(normalize-space(),'Class')) and not(contains(normalize-space(),'Transporter')) and not(contains(normalize-space(),'Bank')) and not(contains(normalize-space(),'Contact'))]]//span[contains(@style,'red') or contains(text(),'*')]"),
                        By.xpath(WC + "//label[.//span[contains(normalize-space(),'" + nameLabel + ":') and not(contains(normalize-space(),'Class')) and not(contains(normalize-space(),'Transporter')) and not(contains(normalize-space(),'Bank')) and not(contains(normalize-space(),'Contact'))]]/following-sibling::div//input"),
                        FieldStyleSpec.TEXT_INPUT,
                        UiElementType.TEXT_FIELD,
                        true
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
