package com.gsl.utils.Selenium.tab;

import com.gsl.constants.FrameworkConstants;
import com.gsl.enums.LogCategory;
import com.gsl.enums.WaitType;
import com.gsl.utils.Log;
import com.gsl.utils.Selenium.JavascriptExecutorUtils;
import com.gsl.utils.Selenium.SeleniumUtils;
import com.gsl.utils.Selenium.WaitUtils;
import org.openqa.selenium.By;

/**
 * Central controller for native ExtJS tab and sub-tab selection and activation verification.
 *
 * <p>Enforces strict native UI driving (CODE_STYLE 5.1 & PAGE_COMPONENT_OBJECT_GUIDE 4a):
 * <ul>
 *   <li>Clicks the tab label span natively.</li>
 *   <li>Waits for ExtJS loading mask to clear.</li>
 *   <li>Asserts that {@code x-tab-active} is present on the tab element.</li>
 *   <li>Optionally verifies a signature field on the newly activated tab.</li>
 * </ul>
 */
public final class ExtJsTabs {

    private ExtJsTabs() {
        // Utility class
    }

    /**
     * Checks if a tab is present and enabled (not disabled) in the UI.
     */
    public static boolean isEnabled(String containerXpath, String tabLabel) {
        if (containerXpath == null || tabLabel == null || tabLabel.isBlank()) {
            return false;
        }
        By tabLabelLocator = By.xpath(containerXpath
                + "//span[normalize-space()='" + tabLabel + "' and contains(@class,'x-tab-inner')]");
        if (!SeleniumUtils.isElementPresent(tabLabelLocator, 1)) {
            return false;
        }
        By disabledTabLocator = By.xpath(containerXpath
                + "//span[normalize-space()='" + tabLabel + "' and contains(@class,'x-tab-inner')]"
                + "/ancestor::*[contains(@class,'x-tab-disabled') or contains(@class,'x-item-disabled') or contains(@class,'x-disabled') or @aria-disabled='true'][1]");
        return !SeleniumUtils.isElementPresent(disabledTabLocator, 1);
    }

    /**
     * Selects a top-level tab or sub-tab by its label text and verifies that it is active.
     */
    public static void select(String containerXpath, String tabLabel) {
        select(containerXpath, tabLabel, null);
    }

    /**
     * Selects a tab by its label text, verifies {@code x-tab-active}, and asserts signature field visibility.
     */
    public static void select(String containerXpath, String tabLabel, By signatureField) {
        if (containerXpath == null || tabLabel == null || tabLabel.isBlank()) {
            return;
        }

        By tabLabelLocator = By.xpath(containerXpath
                + "//span[normalize-space()='" + tabLabel + "' and contains(@class,'x-tab-inner')]");
        By activeTabLocator = By.xpath(containerXpath
                + "//span[normalize-space()='" + tabLabel + "' and contains(@class,'x-tab-inner')]"
                + "/ancestor::*[contains(@class,'x-tab-active') or contains(@class,'x-active') or @aria-selected='true'][1]");

        // If the tab is already active, skip re-clicking
        if (SeleniumUtils.isElementPresent(activeTabLocator, 1)) {
            Log.debug("[ExtJsTabs] Tab '{}' is already active", tabLabel);
            return;
        }

        Log.info("[ExtJsTabs] Switching to tab '{}'", tabLabel);
        WaitUtils.waitForExtMask("Before Tab: " + tabLabel);
        SeleniumUtils.click(tabLabelLocator, WaitType.CLICKABLE, "Tab: " + tabLabel, LogCategory.UI_ACTION);
        SeleniumUtils.elementDisappear(FrameworkConstants.getLoadingMask(), "Loading Mask");
        WaitUtils.waitForExtMask(tabLabel);
        JavascriptExecutorUtils.waitForPageLoad();
        JavascriptExecutorUtils.waitForExtJS();

        // Strict assertion: tab must have x-tab-active
        if (!SeleniumUtils.isElementPresent(activeTabLocator, 5)) {
            throw new IllegalStateException("[ExtJsTabs] Tab '" + tabLabel
                    + "' did not become active (missing 'x-tab-active' on tab container element).");
        }

        if (signatureField != null && !SeleniumUtils.isElementPresent(signatureField, 5)) {
            throw new IllegalStateException("[ExtJsTabs] Tab '" + tabLabel
                    + "' was activated, but signature field is not visible in DOM: " + signatureField);
        }
    }

    /**
     * Selects a vertical sub-tab inside a multi-tab panel (e.g. Statutory, Ledgers, TDS, Shipping).
     */
    public static void selectVerticalSubTab(String containerXpath, String subTabLabel) {
        select(containerXpath, subTabLabel, null);
    }
}
