package com.gsl.pages.pagecomponent.Common.subledger.finance;

import com.gsl.driver.DriverManager;
import com.gsl.enums.LogCategory;
import com.gsl.enums.WaitType;
import com.gsl.pages.enums.CommonButton;
import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.pages.enums.master.SubLedgerGridColumn;
import com.gsl.pages.enums.master.SubLedgerSectionTitle;
import com.gsl.utils.Log;
import com.gsl.utils.Selenium.ActionUtils;
import com.gsl.utils.Selenium.JavascriptExecutorUtils;
import com.gsl.utils.Selenium.SeleniumUtils;
import com.gsl.utils.Selenium.WaitUtils;
import com.gsl.utils.Selenium.field.Checkbox;
import com.gsl.utils.Selenium.field.Combo;
import com.gsl.utils.Selenium.field.LabeledFieldLocator;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;

import java.util.List;

/**
 * Reusable utility for the dual-grid "Finance -> TDS" workflow:
 * <ul>
 *   <li>Header Controls: TDS Applicable checkbox, Specify TDS Source dropdown</li>
 *   <li>Left Master Grid: "TDS Information" (Add Row, Organization Unit, TDS Name, Section)</li>
 *   <li>Right Slave Grid: "Exception Details" (Add Row, Date From/To, Certificate No, Max Limit, TDS Rate)</li>
 * </ul>
 *
 * <p>Strict Native UI: zero {@code store.add} or script injections. Sourced 100% from typed enums.
 */
public class TdsGridUtil {

    private final String containerXpath;
    private final String leftPanelXpath;
    private final String rightPanelXpath;

    private static final String UNLOCKED_GRID_VIEW =
            "//div[contains(@class,'x-grid-scrollbar-clipper') and not(contains(@class,'x-grid-scrollbar-clipper-locked'))]//div[contains(@class,'x-grid-view')]";

    private static final By ACTIVE_EDITOR_INPUT = By.xpath(
            "//div[contains(@class,'x-editor') and not(contains(@class,'x-hide-display'))]//input[not(@type='hidden')] | "
                    + "//div[contains(@class,'x-grid-editor') and not(contains(@class,'x-hide-display'))]//input[not(@type='hidden')]");

    public TdsGridUtil(String containerXpath) {
        this.containerXpath = containerXpath;
        this.leftPanelXpath = containerXpath + "//div[contains(@class,'x-panel') and ./div[contains(@class,'x-panel-header')]//*[normalize-space()='"
                + SubLedgerSectionTitle.TDS_INFORMATION.label() + "']]";
        this.rightPanelXpath = containerXpath + "//div[contains(@class,'x-panel') and ./div[contains(@class,'x-panel-header')]//*[normalize-space()='"
                + SubLedgerSectionTitle.EXCEPTION_DETAILS.label() + "']]";
    }

    /**
     * Configures the full TDS sub-tab: toggles applicability, selects source, and adds TDS rows with exceptions.
     */
    public TdsGridUtil configureTds(boolean applicable, String tdsSource, List<TdsRowEntry> rows) {
        setTdsApplicable(applicable);
        if (applicable) {
            if (tdsSource != null && !tdsSource.isBlank()) {
                selectTdsSource(tdsSource);
            }
            if (rows != null && !rows.isEmpty()) {
                for (TdsRowEntry row : rows) {
                    addTdsRowWithExceptions(row);
                }
            }
        }
        return this;
    }

    public void setTdsApplicable(boolean applicable) {
        By chk = LabeledFieldLocator.checkboxFor(containerXpath, SubLedgerFieldLabel.TDS_APPLICABLE.label());
        Checkbox.set(chk, SubLedgerFieldLabel.TDS_APPLICABLE.label(), applicable);
        JavascriptExecutorUtils.waitForExtJS();
    }

    public void selectTdsSource(String tdsSource) {
        By srcInput = LabeledFieldLocator.inputFor(containerXpath, SubLedgerFieldLabel.SPECIFY_TDS_SOURCE.label());
        Combo.select(srcInput, SubLedgerFieldLabel.SPECIFY_TDS_SOURCE.label(), tdsSource);
        JavascriptExecutorUtils.waitForExtJS();
    }

    public void addTdsRowWithExceptions(TdsRowEntry row) {
        if (row == null || row.tdsName() == null || row.tdsName().isBlank()) {
            return;
        }

        Log.info("[TdsGridUtil] Adding TDS row: OU='{}', Name='{}', Exceptions={}",
                row.organizationUnit(), row.tdsName(), row.exceptions() != null ? row.exceptions().size() : 0);

        clickAddTdsRow();
        JavascriptExecutorUtils.waitForExtJS();

        // In the unlocked TDS Information grid view:
        // td[1]=Organization Unit (editable combo)
        // td[2]=TDS Name (editable combo)
        // td[3]=Section (read-only auto-filled by ERP)
        if (row.organizationUnit() != null && !row.organizationUnit().isBlank()) {
            setCellCombo(leftPanelXpath, -1, 1, row.organizationUnit(), SubLedgerGridColumn.ORGANIZATION_UNIT.label());
        }
        setCellCombo(leftPanelXpath, -1, 2, row.tdsName(), SubLedgerGridColumn.TDS_NAME.label());

        if (row.exceptions() != null && !row.exceptions().isEmpty()) {
            selectTdsRow(-1);
            for (TdsExceptionEntry ex : row.exceptions()) {
                addExceptionRow(ex);
            }
        }
    }

    public void clickAddTdsRow() {
        By addRowBtn = CommonButton.ADD_ROW.scopedLocator(leftPanelXpath);
        SeleniumUtils.click(addRowBtn, WaitType.CLICKABLE, "Add Row (TDS Information)", LogCategory.UI_ACTION);
        WaitUtils.waitForExtMask("Add TDS Row");
        JavascriptExecutorUtils.waitForExtJS();
    }

    public void selectTdsRow(int rowIndex) {
        String r = (rowIndex < 0) ? "[last()]" : "[" + (rowIndex + 1) + "]";
        // Dismiss any lingering active editor before selecting row to prevent validation popup
        if (SeleniumUtils.isElementPresent(ACTIVE_EDITOR_INPUT, 1)) {
            new org.openqa.selenium.interactions.Actions(DriverManager.getDriver()).sendKeys(Keys.ESCAPE).perform();
            JavascriptExecutorUtils.waitForExtJS();
        }
        // Click td[1] of the unlocked row to select it safely without touching delete icon
        By rowLoc = By.xpath(leftPanelXpath + UNLOCKED_GRID_VIEW + "//table[contains(@class,'x-grid-item')]" + r + "//td[1]");
        SeleniumUtils.click(rowLoc, WaitType.CLICKABLE, "Select TDS Row " + r, LogCategory.UI_ACTION);
        WaitUtils.waitForExtMask("Select TDS Row " + r);
        JavascriptExecutorUtils.waitForExtJS();
    }

    public void addExceptionRow(TdsExceptionEntry ex) {
        if (ex == null) {
            return;
        }

        clickAddExceptionRow();
        JavascriptExecutorUtils.waitForExtJS();

        // In Exception Details unlocked grid view: td[1]=Date From, td[2]=Date To, td[3]=Cert No, td[4]=Max Limit, td[5]=TDS Rate
        if (ex.dateFrom() != null && !ex.dateFrom().isBlank()) {
            setCellText(rightPanelXpath, -1, 1, ex.dateFrom(), SubLedgerGridColumn.DATE_FROM.label());
        }
        if (ex.dateTo() != null && !ex.dateTo().isBlank()) {
            setCellText(rightPanelXpath, -1, 2, ex.dateTo(), SubLedgerGridColumn.DATE_TO.label());
        }
        if (ex.certificateNo() != null && !ex.certificateNo().isBlank()) {
            setCellText(rightPanelXpath, -1, 3, ex.certificateNo(), SubLedgerGridColumn.CERTIFICATE_NO.label());
        }
        if (ex.maxLimit() != null && !ex.maxLimit().isBlank()) {
            setCellText(rightPanelXpath, -1, 4, ex.maxLimit(), SubLedgerGridColumn.MAX_LIMIT.label());
        }
        if (ex.rate() != null && !ex.rate().isBlank()) {
            setCellText(rightPanelXpath, -1, 5, ex.rate(), SubLedgerGridColumn.TDS_RATE.label());
        }
    }

    public void clickAddExceptionRow() {
        By addRowBtn = CommonButton.ADD_ROW.scopedLocator(rightPanelXpath);
        SeleniumUtils.click(addRowBtn, WaitType.CLICKABLE, "Add Row (Exception Details)", LogCategory.UI_ACTION);
        WaitUtils.waitForExtMask("Add Exception Row");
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
            Log.debug("[TdsGridUtil] {}: single click did not open editor, trying double click", logTag);
            ActionUtils.doubleClick(cell);
            JavascriptExecutorUtils.waitForExtJS();
        }
    }

    private void setCellCombo(String panelXpath, int rowIndex, int colIndex, String value, String desc) {
        String r = rowSelector(rowIndex);
        By cellLoc = By.xpath(panelXpath + UNLOCKED_GRID_VIEW + "//table[contains(@class,'x-grid-item')]" + r + "//td[" + colIndex + "]//div[contains(@class,'x-grid-cell-inner')] | "
                + panelXpath + UNLOCKED_GRID_VIEW + "//table[contains(@class,'x-grid-item')]" + r + "//td[" + colIndex + "]");

        openCellForEdit(cellLoc, desc + " Cell Row " + r);

        if (SeleniumUtils.isElementPresent(ACTIVE_EDITOR_INPUT, 2)) {
            SeleniumUtils.clear(ACTIVE_EDITOR_INPUT, desc + " Inline Editor");
            SeleniumUtils.sendKeys(ACTIVE_EDITOR_INPUT, WaitType.VISIBLE, value, desc + " Inline Editor");
            JavascriptExecutorUtils.waitForExtJS();

            dismissTransientErrorPopup();

            By optionLoc = LabeledFieldLocator.boundlistOptionFor(value);
            String boundlistRoot = LabeledFieldLocator.boundlistRootXpath();
            try {
                if (SeleniumUtils.isElementPresent(optionLoc, 2)) {
                    SeleniumUtils.click(optionLoc, WaitType.CLICKABLE, desc + " Option: " + value, LogCategory.UI_ACTION);
                } else if (SeleniumUtils.isElementPresent(By.xpath(boundlistRoot), 1)) {
                    SeleniumUtils.clickBoundlistOptionAcrossPages(boundlistRoot, optionLoc, desc + " Option: " + value);
                } else {
                    SeleniumUtils.pressTab(ACTIVE_EDITOR_INPUT, desc + " TAB Commit");
                }
            } catch (Exception e) {
                Log.warn("[TdsGridUtil] Boundlist click for {} hit exception: {} — falling back to TAB commit", desc, e.getMessage());
                dismissTransientErrorPopup();
                try {
                    SeleniumUtils.pressTab(ACTIVE_EDITOR_INPUT, desc + " TAB Commit Fallback");
                } catch (Exception ignored) {}
            }
            WaitUtils.waitForExtMask("Select " + desc);
            JavascriptExecutorUtils.waitForExtJS();
            dismissTransientErrorPopup();
        } else {
            Log.warn("[TdsGridUtil] Active editor input not found after openCellForEdit for {}", desc);
        }
    }

    private void dismissTransientErrorPopup() {
        try {
            By errorOkBtn = By.xpath("//div[contains(@class,'x-message-box') or contains(@class,'x-window')][.//div[contains(@class,'x-window-header')]//*[normalize-space()='Error' or normalize-space()='Warning']]//a[.//span[normalize-space()='" + CommonButton.OK.label() + "']] | "
                    + "//div[contains(@class,'x-message-box')]//span[normalize-space()='" + CommonButton.OK.label() + "']/ancestor::a");
            if (SeleniumUtils.isElementPresent(errorOkBtn, 1)) {
                Log.warn("[TdsGridUtil] Dismissing transient Error popup via OK button");
                DriverManager.getDriver().findElement(errorOkBtn).click();
                JavascriptExecutorUtils.waitForExtJS();
            }
        } catch (Exception ignored) {}
    }

    private void setCellText(String panelXpath, int rowIndex, int colIndex, String value, String desc) {
        String r = rowSelector(rowIndex);
        By cellLoc = By.xpath(panelXpath + UNLOCKED_GRID_VIEW + "//table[contains(@class,'x-grid-item')]" + r + "//td[" + colIndex + "]//div[contains(@class,'x-grid-cell-inner')] | "
                + panelXpath + UNLOCKED_GRID_VIEW + "//table[contains(@class,'x-grid-item')]" + r + "//td[" + colIndex + "]");

        openCellForEdit(cellLoc, desc + " Cell Row " + r);

        if (SeleniumUtils.isElementPresent(ACTIVE_EDITOR_INPUT, 2)) {
            SeleniumUtils.clear(ACTIVE_EDITOR_INPUT, desc + " Inline Input");
            SeleniumUtils.sendKeys(ACTIVE_EDITOR_INPUT, WaitType.VISIBLE, value, desc + " Inline Input");
            SeleniumUtils.pressTab(ACTIVE_EDITOR_INPUT, desc + " TAB Commit");
            JavascriptExecutorUtils.waitForExtJS();
        } else {
            Log.warn("[TdsGridUtil] Active editor input not found after openCellForEdit for {}", desc);
        }
    }

    public int getTdsRowCount() {
        By rowsLoc = By.xpath(leftPanelXpath + UNLOCKED_GRID_VIEW + "//table[contains(@class,'x-grid-item')]");
        return DriverManager.getDriver().findElements(rowsLoc).size();
    }

    public int getExceptionRowCount() {
        By rowsLoc = By.xpath(rightPanelXpath + UNLOCKED_GRID_VIEW + "//table[contains(@class,'x-grid-item')]");
        return DriverManager.getDriver().findElements(rowsLoc).size();
    }
}
