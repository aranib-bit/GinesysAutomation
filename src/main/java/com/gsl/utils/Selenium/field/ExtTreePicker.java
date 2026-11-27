package com.gsl.utils.Selenium.field;

import com.gsl.driver.DriverManager;
import com.gsl.enums.LogCategory;
import com.gsl.enums.WaitType;
import com.gsl.utils.Log;
import com.gsl.utils.Selenium.JavascriptExecutorUtils;
import com.gsl.utils.Selenium.SeleniumUtils;
import com.gsl.utils.Selenium.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.util.List;

/**
 * Native Selenium controller for ExtJS {@code custtreepicker} / tree-dropdown fields
 * (e.g. "Group:*" in Add Ledger).
 *
 * <p>Opens the tree picker via its trigger/input, expands collapsed parent nodes if needed,
 * and clicks the matching node natively without ExtJS value-injection hacks.
 */
public final class ExtTreePicker {

    private static final String VISIBLE_TREE_PICKER =
            "//div[contains(@class,'x-tree-panel') and not(contains(@class,'x-hidden-offsets')) and not(contains(@style,'display: none'))]";

    private ExtTreePicker() {}

    /**
     * Selects a node by its visible label in an ExtJS tree picker field.
     */
    public static void select(By inputLocator, String fieldLabel, String nodeText) {
        if (nodeText == null || nodeText.isBlank()) {
            return;
        }
        if (!SeleniumUtils.isElementPresent(inputLocator, 5)) {
            throw new IllegalStateException("[ExtTreePicker] Field not found: " + fieldLabel);
        }

        // Open picker via trigger (or input fallback)
        By triggerLocator = By.xpath("(" + extractXpath(inputLocator) + ")/ancestor::div[contains(@class,'x-form-trigger-wrap')][1]//div[contains(@class,'x-form-trigger')]");
        if (SeleniumUtils.isElementPresent(triggerLocator, 2)) {
            SeleniumUtils.click(triggerLocator, WaitType.CLICKABLE, fieldLabel + " trigger", LogCategory.UI_ACTION);
        } else {
            SeleniumUtils.click(inputLocator, WaitType.CLICKABLE, fieldLabel, LogCategory.UI_ACTION);
        }
        JavascriptExecutorUtils.waitForExtJS();
        WaitUtils.waitForExtMask("Open " + fieldLabel);

        // Try direct visible node match first; if not visible, expand collapsed tree nodes iteratively
        String targetXpath = VISIBLE_TREE_PICKER + "//span[contains(@class,'x-tree-node-text') and normalize-space()='" + nodeText + "']";
        By targetNode = By.xpath(targetXpath);
        for (int attempt = 0; attempt < 5 && !SeleniumUtils.isElementPresent(targetNode, 1); attempt++) {
            List<WebElement> expanders = DriverManager.getDriver().findElements(
                    By.xpath(VISIBLE_TREE_PICKER + "//tr[not(contains(@class,'x-grid-tree-node-expanded'))]//img[contains(@class,'x-tree-expander')] | "
                            + VISIBLE_TREE_PICKER + "//tr[not(contains(@class,'x-grid-tree-node-expanded'))]//div[contains(@class,'x-tree-expander')]"));
            if (expanders.isEmpty()) {
                break;
            }
            for (WebElement exp : expanders) {
                try {
                    if (exp.isDisplayed()) {
                        exp.click();
                        JavascriptExecutorUtils.waitForExtJS();
                    }
                } catch (Exception ignored) {
                    // Tree rerenders as nodes expand
                }
            }
        }

        if (!SeleniumUtils.isElementPresent(targetNode, 3)) {
            targetNode = By.xpath(VISIBLE_TREE_PICKER + "//span[contains(@class,'x-tree-node-text') and contains(normalize-space(),'" + nodeText + "')]");
        }
        if (!SeleniumUtils.isElementPresent(targetNode, 3)) {
            throw new IllegalStateException("[ExtTreePicker] Tree node '" + nodeText + "' not found for field '" + fieldLabel + "'");
        }

        SeleniumUtils.click(targetNode, WaitType.CLICKABLE, fieldLabel + " -> " + nodeText, LogCategory.UI_ACTION);
        JavascriptExecutorUtils.waitForExtJS();
        WaitUtils.waitForExtMask("Select " + fieldLabel);
        Log.info("[ExtTreePicker] Selected '{}' in '{}'", nodeText, fieldLabel);
    }

    private static String extractXpath(By locator) {
        String s = locator.toString();
        return s.startsWith("By.xpath: ") ? s.substring("By.xpath: ".length()) : s;
    }
}
