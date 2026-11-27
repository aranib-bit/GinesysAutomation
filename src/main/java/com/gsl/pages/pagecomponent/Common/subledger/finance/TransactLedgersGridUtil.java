package com.gsl.pages.pagecomponent.Common.subledger.finance;

import com.gsl.driver.DriverManager;
import com.gsl.enums.LogCategory;
import com.gsl.enums.WaitType;
import com.gsl.pages.enums.CommonButton;
import com.gsl.pages.enums.master.SubLedgerSectionTitle;
import com.gsl.utils.Log;
import com.gsl.utils.Selenium.ActionUtils;
import com.gsl.utils.Selenium.JavascriptExecutorUtils;
import com.gsl.utils.Selenium.SeleniumUtils;
import com.gsl.utils.Selenium.WaitUtils;
import com.gsl.utils.Selenium.field.LabeledFieldLocator;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;

import java.util.List;

/**
 * Reusable utility for the dual-grid "Finance -> General Ledger" workflow:
 * <ul>
 *   <li>Left Master Grid: "Allow to Transact with these Ledgers" (Add Row, select General Ledger, Extinct toggle)</li>
 *   <li>Right Slave Grid: "Applicable Sites" (Select Site modal dialog, multi-site selection, Extinct toggle)</li>
 * </ul>
 *
 * <p>Strict Native UI: zero {@code store.add} or script injections. Sourced 100% from typed enums.
 */
public class TransactLedgersGridUtil {

    private final String containerXpath;
    private final String leftPanelXpath;
    private final String rightPanelXpath;

    private static final String UNLOCKED_GRID_VIEW =
            "//div[contains(@class,'x-grid-scrollbar-clipper') and not(contains(@class,'x-grid-scrollbar-clipper-locked'))]//div[contains(@class,'x-grid-view')]";

    private static final By ACTIVE_EDITOR_INPUT = By.xpath(
            "//div[contains(@class,'x-editor') and not(contains(@class,'x-hide-display'))]//input[not(@type='hidden')] | "
                    + "//div[contains(@class,'x-grid-editor') and not(contains(@class,'x-hide-display'))]//input[not(@type='hidden')]");

    public TransactLedgersGridUtil(String containerXpath) {
        this.containerXpath = containerXpath;
        this.leftPanelXpath = containerXpath + "//div[contains(@class,'x-panel') and ./div[contains(@class,'x-panel-header')]//*[translate(normalize-space(), 'ABCDEFGHIJKLMNOPQRSTUVWXYZ', 'abcdefghijklmnopqrstuvwxyz')='"
                + SubLedgerSectionTitle.ALLOW_TRANSACT_WITH_LEDGERS.label().toLowerCase() + "']]";
        this.rightPanelXpath = containerXpath + "//div[contains(@class,'x-panel') and ./div[contains(@class,'x-panel-header')]//*[normalize-space()='"
                + SubLedgerSectionTitle.APPLICABLE_SITES.label() + "']]";
    }

    /**
     * Adds a list of ledger entries with their assigned sites.
     */
    public TransactLedgersGridUtil fillLedgers(List<TransactLedgerEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            return this;
        }
        for (TransactLedgerEntry entry : entries) {
            addLedgerWithSites(entry.ledgerName(), entry.extinct(), entry.applicableSites());
        }
        return this;
    }

    /**
     * Adds a single ledger row, optionally sets Extinct, and assigns applicable sites.
     */
    public TransactLedgersGridUtil addLedgerWithSites(String ledgerName, boolean extinct, List<String> sites) {
        if (ledgerName == null || ledgerName.isBlank()) {
            return this;
        }

        Log.info("[TransactLedgersGridUtil] Adding Ledger '{}' (extinct={}, sites={})", ledgerName, extinct, sites);

        clickAddLedgerRow();
        JavascriptExecutorUtils.waitForExtJS();

        // Target the newly added row ([last()])
        setLedgerName(-1, ledgerName);

        if (extinct) {
            toggleLedgerExtinct(-1);
        }

        if (sites != null && !sites.isEmpty()) {
            WaitUtils.waitForExtMask("Before Select Ledger Row");
            selectLedgerRow(-1);
            assignSites(sites);
        }

        return this;
    }

    public void clickAddLedgerRow() {
        By addRowBtn = CommonButton.ADD_ROW.scopedLocator(leftPanelXpath);
        SeleniumUtils.click(addRowBtn, WaitType.CLICKABLE, "Add Row (General Ledgers)", LogCategory.UI_ACTION);
        WaitUtils.waitForExtMask("Add Ledger Row");
        JavascriptExecutorUtils.waitForExtJS();
    }

    private String rowSelector(int rowIndex) {
        return (rowIndex < 0) ? "[last()]" : "[" + (rowIndex + 1) + "]";
    }

    private void openCellForEdit(By cell, String logTag) {
        WaitUtils.waitForExtMask("Before " + logTag);
        SeleniumUtils.click(cell, WaitType.CLICKABLE, logTag, LogCategory.UI_ACTION);
        JavascriptExecutorUtils.waitForExtJS();
        int shortWaitSeconds = 2;
        if (!SeleniumUtils.isElementPresent(ACTIVE_EDITOR_INPUT, shortWaitSeconds)) {
            Log.debug("[TransactLedgersGridUtil] {}: single click did not open editor, trying double click", logTag);
            ActionUtils.doubleClick(cell);
            JavascriptExecutorUtils.waitForExtJS();
        }
    }

    public void setLedgerName(int rowIndex, String ledgerName) {
        String r = rowSelector(rowIndex);
        // In the unlocked grid view: Column 1 is General Ledger Name (Column 1 of locked view is delete icon)
        By cellLoc = By.xpath(leftPanelXpath + UNLOCKED_GRID_VIEW + "//table[contains(@class,'x-grid-item')]" + r + "//td[1]//div[contains(@class,'x-grid-cell-inner')] | "
                + leftPanelXpath + UNLOCKED_GRID_VIEW + "//table[contains(@class,'x-grid-item')]" + r + "//td[1]");

        openCellForEdit(cellLoc, "General Ledger Cell Row " + r);

        if (SeleniumUtils.isElementPresent(ACTIVE_EDITOR_INPUT, 2)) {
            SeleniumUtils.clear(ACTIVE_EDITOR_INPUT, "GL Inline Editor");
            SeleniumUtils.sendKeys(ACTIVE_EDITOR_INPUT, WaitType.VISIBLE, ledgerName, "GL Inline Editor");
            JavascriptExecutorUtils.waitForExtJS();

            By optionLoc = LabeledFieldLocator.boundlistOptionFor(ledgerName);
            String boundlistRoot = LabeledFieldLocator.boundlistRootXpath();
            if (SeleniumUtils.isElementPresent(optionLoc, 2)) {
                SeleniumUtils.click(optionLoc, WaitType.CLICKABLE, "GL Option: " + ledgerName, LogCategory.UI_ACTION);
            } else if (SeleniumUtils.isElementPresent(By.xpath(boundlistRoot), 1)) {
                SeleniumUtils.clickBoundlistOptionAcrossPages(boundlistRoot, optionLoc, "GL Option: " + ledgerName);
            } else {
                SeleniumUtils.pressTab(ACTIVE_EDITOR_INPUT, "GL TAB Commit");
            }
            WaitUtils.waitForExtMask("Select GL " + ledgerName);
            JavascriptExecutorUtils.waitForExtJS();
        } else {
            Log.warn("[TransactLedgersGridUtil] Active editor input not found after openCellForEdit for General Ledger");
        }
    }

    public void toggleLedgerExtinct(int rowIndex) {
        String r = rowSelector(rowIndex);
        // In the unlocked grid view: Column 2 is Extinct checkbox
        By extinctCellLoc = By.xpath(leftPanelXpath + UNLOCKED_GRID_VIEW + "//table[contains(@class,'x-grid-item')]" + r + "//td[2]//input | "
                + leftPanelXpath + UNLOCKED_GRID_VIEW + "//table[contains(@class,'x-grid-item')]" + r + "//td[2]");
        SeleniumUtils.click(extinctCellLoc, WaitType.CLICKABLE, "Ledger Extinct Checkbox Row " + r, LogCategory.UI_ACTION);
        JavascriptExecutorUtils.waitForExtJS();
    }

    public void selectLedgerRow(int rowIndex) {
        String r = rowSelector(rowIndex);
        // Dismiss any active editor before selecting a row to avoid validation dialogs
        if (SeleniumUtils.isElementPresent(ACTIVE_EDITOR_INPUT, 1)) {
            new org.openqa.selenium.interactions.Actions(DriverManager.getDriver()).sendKeys(Keys.ESCAPE).perform();
            JavascriptExecutorUtils.waitForExtJS();
        }
        // Click td[1] of the unlocked row to select it safely without clicking delete button
        By rowLoc = By.xpath(leftPanelXpath + UNLOCKED_GRID_VIEW + "//table[contains(@class,'x-grid-item')]" + r + "//td[1]");
        SeleniumUtils.click(rowLoc, WaitType.CLICKABLE, "Select Ledger Row " + r, LogCategory.UI_ACTION);
        WaitUtils.waitForExtMask("Select Ledger Row " + r);
        JavascriptExecutorUtils.waitForExtJS();
    }

    public void assignSites(List<String> siteNames) {
        if (siteNames == null || siteNames.isEmpty()) {
            return;
        }
        clickSelectSite();
        com.gsl.pages.pagecomponent.Common.SelectApplicableSitePopup.selectAndPopulate(siteNames);
    }

    public void clickSelectSite() {
        By selectSiteBtn = CommonButton.SELECT_SITE.scopedLocator(rightPanelXpath);
        SeleniumUtils.click(selectSiteBtn, WaitType.CLICKABLE, CommonButton.SELECT_SITE.label(), LogCategory.UI_ACTION);
        WaitUtils.waitForExtMask("Open Select Site");
        JavascriptExecutorUtils.waitForExtJS();
    }

    public int getLedgerRowCount() {
        By rowsLoc = By.xpath(leftPanelXpath + UNLOCKED_GRID_VIEW + "//table[contains(@class,'x-grid-item')]");
        return DriverManager.getDriver().findElements(rowsLoc).size();
    }

    public int getApplicableSiteRowCount() {
        By rowsLoc = By.xpath(rightPanelXpath + UNLOCKED_GRID_VIEW + "//table[contains(@class,'x-grid-item')]");
        return DriverManager.getDriver().findElements(rowsLoc).size();
    }
}
