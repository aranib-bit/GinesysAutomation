package com.gsl.pages.pagecomponent.Common;

import com.gsl.driver.DriverManager;
import com.gsl.enums.LogCategory;
import com.gsl.enums.WaitType;
import com.gsl.pages.enums.CommonButton;
import com.gsl.utils.Log;
import com.gsl.utils.Selenium.JavascriptExecutorUtils;
import com.gsl.utils.Selenium.SeleniumUtils;
import com.gsl.utils.Selenium.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.util.List;

/**
 * Reusable popup component for Ginesys "Select Applicable Site" / "Select Site" modal dialogs
 * (used in Sub-Ledger Finance -> General Ledger -> Applicable Sites and Finance -> Ledger -> Applicable Sites).
 *
 * <p>Uses native Selenium clicks, search filtering, and row-checker verification.
 */
public final class SelectApplicableSitePopup {

    private static final String MODAL_XPATH =
            "//div[contains(@class,'x-window') and not(contains(@class,'x-hidden-offsets')) "
                    + "and not(contains(@style,'display: none'))]"
                    + "[.//div[contains(@class,'x-window-header')]//*[contains(text(),'Select Applicable Site') or contains(text(),'Select Site')]]";

    private SelectApplicableSitePopup() {}

    /**
     * Waits for the "Select Applicable Site" modal, selects every site in {@code siteNames}
     * (via visible rows or Search filter), and clicks Populate (falling back to OK).
     */
    public static void selectAndPopulate(List<String> siteNames) {
        if (siteNames == null || siteNames.isEmpty()) {
            return;
        }
        if (!SeleniumUtils.isElementPresent(By.xpath(MODAL_XPATH), 8)) {
            Log.warn("[SelectApplicableSitePopup] Select Site popup window did not appear!");
            return;
        }

        for (String site : siteNames) {
            if (site == null || site.isBlank()) {
                continue;
            }
            boolean selected = trySelectVisibleRow(site);
            if (!selected) {
                selected = trySearchAndSelect(site);
            }
            if (!selected) {
                Log.warn("[SelectApplicableSitePopup] Site '{}' could not be found or selected in Select Site modal", site);
            }
        }

        By populateBtn = CommonButton.POPULATE.scopedLocator(MODAL_XPATH);
        if (!SeleniumUtils.isElementPresent(populateBtn, 2)) {
            populateBtn = CommonButton.OK.scopedLocator(MODAL_XPATH);
        }
        SeleniumUtils.click(populateBtn, WaitType.CLICKABLE, CommonButton.POPULATE.label() + " (Select Site Modal)", LogCategory.UI_ACTION);
        WaitUtils.waitForExtMask("Assign Sites");
        JavascriptExecutorUtils.waitForExtJS();
        try {
            WaitUtils.untilInvisible(By.xpath(MODAL_XPATH), 8);
        } catch (Exception e) {
            Log.warn("[SelectApplicableSitePopup] Select Site modal did not disappear within 8s: {}", e.getMessage());
        }
    }

    private static boolean trySelectVisibleRow(String site) {
        List<WebElement> rowTables = DriverManager.getDriver().findElements(
                By.xpath(MODAL_XPATH + "//div[contains(@class,'x-grid-item-container')]//table[contains(@class,'x-grid-item')]"));
        for (WebElement row : rowTables) {
            List<WebElement> cells = row.findElements(By.xpath(".//td"));
            if (cells.size() >= 2 && cells.get(1).getText().trim().equalsIgnoreCase(site)) {
                ensureRowSelected(row, cells.get(0));
                Log.info("[SelectApplicableSitePopup] Successfully selected site '{}' in Select Site modal", site);
                return true;
            }
        }
        return false;
    }

    private static boolean trySearchAndSelect(String site) {
        By searchBox = By.xpath(MODAL_XPATH
                + "//input[contains(@class,'x-form-field') and (contains(@placeholder,'Search') or contains(@class,'search'))]");
        if (!SeleniumUtils.isElementPresent(searchBox, 2)) {
            return false;
        }
        SeleniumUtils.clear(searchBox, "Site Modal Search Box");
        SeleniumUtils.sendKeys(searchBox, WaitType.VISIBLE, site, "Site Modal Search Box");
        JavascriptExecutorUtils.waitForExtJS();
        WaitUtils.waitForExtMask("Filter Sites by " + site);

        List<WebElement> filteredRows = DriverManager.getDriver().findElements(
                By.xpath(MODAL_XPATH + "//div[contains(@class,'x-grid-item-container')]//table[contains(@class,'x-grid-item')]"));
        for (WebElement row : filteredRows) {
            List<WebElement> cells = row.findElements(By.xpath(".//td"));
            if (cells.size() >= 2 && cells.get(1).getText().trim().equalsIgnoreCase(site)) {
                ensureRowSelected(row, cells.get(0));
                Log.info("[SelectApplicableSitePopup] Successfully selected site '{}' via search in Select Site modal", site);
                return true;
            }
        }
        return false;
    }

    private static void ensureRowSelected(WebElement row, WebElement checkCell) {
        String rowClass = row.getAttribute("class");
        if (rowClass != null && rowClass.contains("x-grid-item-selected")) {
            return;
        }
        List<WebElement> checkers = checkCell.findElements(By.xpath(".//div[contains(@class,'x-grid-row-checker')]"));
        if (!checkers.isEmpty() && checkers.get(0).isDisplayed()) {
            checkers.get(0).click();
        } else {
            checkCell.click();
        }
        JavascriptExecutorUtils.waitForExtJS();
        String afterClass = row.getAttribute("class");
        if (afterClass == null || !afterClass.contains("x-grid-item-selected")) {
            checkCell.click();
            JavascriptExecutorUtils.waitForExtJS();
        }
    }
}
