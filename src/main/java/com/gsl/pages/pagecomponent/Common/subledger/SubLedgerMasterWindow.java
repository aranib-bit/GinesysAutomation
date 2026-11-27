package com.gsl.pages.pagecomponent.Common.subledger;

import com.gsl.enums.LogCategory;
import com.gsl.enums.SubLedgerDomain;
import com.gsl.pages.Common.DocumentMessageBox;
import com.gsl.pages.VerifiablePage;
import com.gsl.reports.ReportLogger;
import com.gsl.utils.Selenium.SeleniumUtils;
import org.openqa.selenium.By;

/**
 * Common base facade for all Sub-Ledger Add/Edit modal windows
 * (Vendor in Procurement, Sub Ledger - Others in Finance,
 * Sub Ledger - Employees in Finance, Customer in Sales).
 *
 * <p>
 * Composes tab components and delegates interactions based on
 * {@link SubLedgerDomain}.
 * Parallels {@code ApVoucherAdd} / {@code ArVoucherAdd} in the Voucher
 * architecture.
 */
public abstract class SubLedgerMasterWindow implements VerifiablePage {

    protected final SubLedgerDomain domain;
    protected final SubLedgerHeaderPanel headerPanel;
    protected final SubLedgerGeneralTab generalTab;
    protected final SubLedgerProcurementTab procurementTab;
    protected final SubLedgerSalesTab salesTab;
    protected final SubLedgerFinanceTab financeTab;
    protected final SubLedgerProductionTab productionTab;
    protected final SubLedgerUdfTab udfTab;
    protected final SubLedgerFooterBase footer;
    private com.gsl.validation.ui.master.SubLedgerUiValidationStage uiStage;

    protected SubLedgerMasterWindow(SubLedgerDomain domain) {
        this.domain = domain != null ? domain : SubLedgerDomain.VENDOR;
        com.gsl.validation.ui.UiStyleScope.set(this.domain);
        this.headerPanel = new SubLedgerHeaderPanel(this.domain);
        this.generalTab = new SubLedgerGeneralTab();
        this.procurementTab = new SubLedgerProcurementTab();
        this.salesTab = new SubLedgerSalesTab();
        this.financeTab = new SubLedgerFinanceTab();
        this.productionTab = new SubLedgerProductionTab();
        this.udfTab = new SubLedgerUdfTab();
        this.footer = new SubLedgerFooterBase();
    }

    /** Lazy UI validation stage for this master creation window (VR-07). */
    public com.gsl.validation.ui.master.SubLedgerUiValidationStage uiStage() {
        if (uiStage == null) {
            com.gsl.validation.ui.master.SubLedgerUiSpec spec = com.gsl.validation.ui.master.SubLedgerUiSpecRegistry
                    .getSpecFor(domain);
            uiStage = com.gsl.validation.ui.master.SubLedgerUiValidationStage.forSpec(spec);
        }
        return uiStage;
    }

    public SubLedgerDomain getDomain() {
        return domain;
    }

    public String getWindowTitleText() {
        By titleLocator = By.xpath(domain.getWindowContainerXPath()
                + "//div[contains(@class,'x-window-header')]//*[contains(@class,'x-title-text')]");
        if (SeleniumUtils.isElementPresent(titleLocator, 5)) {
            return SeleniumUtils.getText(titleLocator, "Window Title");
        }
        return null;
    }

    @Override
    public void verifyOnThisPage() {
        By windowLocator = By.xpath(domain.getWindowContainerXPath());
        if (!SeleniumUtils.isElementPresent(windowLocator, 10)) {
            throw new IllegalStateException(
                    "Expected the " + domain.getDisplayName() + " Add/Edit form to be open (expected: '"
                            + domain.getAddFormHeader() + "' / '" + domain.getEditFormHeader()
                            + "') but modal window was not found in DOM.");
        }
        String actual = getWindowTitleText();
        boolean matchesHeader = actual != null
                && (actual.equalsIgnoreCase(domain.getAddFormHeader())
                        || actual.equalsIgnoreCase(domain.getEditFormHeader())
                        || actual.toLowerCase().contains(domain.getDisplayName().toLowerCase()));

        if (!matchesHeader && actual != null) {
            ReportLogger.warn("Window title text '" + actual
                    + "' did not match expected '" + domain.getAddFormHeader() + "', but modal window is present.");
        }
        ReportLogger.info(LogCategory.VALIDATION, "Verified on " + domain.getDisplayName() + " Add/Edit modal window");
    }

    // ── Header Information ───────────────────────────────────────────────────

    public SubLedgerMasterWindow setSubLedgerId(String id) {
        headerPanel.setSubLedgerId(id);
        return this;
    }

    public SubLedgerMasterWindow setName(String name) {
        headerPanel.setName(name);
        return this;
    }

    public SubLedgerMasterWindow setAlias(String alias) {
        headerPanel.setAlias(alias);
        return this;
    }

    // ── Tab Accessors ────────────────────────────────────────────────────────

    public SubLedgerGeneralTab generalTab() {
        assertTabSupported(com.gsl.enums.SubLedgerTab.GENERAL);
        return generalTab.switchToTab();
    }

    public SubLedgerProcurementTab procurementTab() {
        assertTabSupported(com.gsl.enums.SubLedgerTab.PROCUREMENT);
        return procurementTab.switchToTab();
    }

    public SubLedgerSalesTab salesTab() {
        assertTabSupported(com.gsl.enums.SubLedgerTab.SALES);
        return salesTab.switchToTab();
    }

    public SubLedgerFinanceTab financeTab() {
        assertTabSupported(com.gsl.enums.SubLedgerTab.FINANCE);
        return financeTab.switchToTab();
    }

    public SubLedgerProductionTab productionTab() {
        assertTabSupported(com.gsl.enums.SubLedgerTab.PRODUCTION);
        return productionTab.switchToTab();
    }

    public SubLedgerUdfTab udfTab() {
        assertTabSupported(com.gsl.enums.SubLedgerTab.USER_DEFINED_FIELDS);
        return udfTab.switchToTab();
    }

    /**
     * Checks if a tab is present and interactable (not disabled) in the UI.
     */
    public boolean isTabEnabled(com.gsl.enums.SubLedgerTab tab) {
        if (tab == null) return false;
        return com.gsl.utils.Selenium.tab.ExtJsTabs.isEnabled(domain.getWindowContainerXPath(), tab.label());
    }

    private void assertTabSupported(com.gsl.enums.SubLedgerTab tab) {
        if (!domain.layout().hasTab(tab)) {
            throw new UnsupportedOperationException("Tab '" + tab + "' is not supported for domain " + domain);
        }
    }

    // ── Actions ──────────────────────────────────────────────────────────────

    public void clickSave() {
        footer.clickSave();
    }

    public DocumentMessageBox clickClose() {
        return footer.clickClose();
    }
}
