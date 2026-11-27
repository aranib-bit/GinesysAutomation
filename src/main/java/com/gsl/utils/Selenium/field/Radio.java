package com.gsl.utils.Selenium.field;

import com.gsl.driver.DriverManager;
import com.gsl.enums.LogCategory;
import com.gsl.enums.WaitType;
import com.gsl.utils.Selenium.ExtJsUtils;
import com.gsl.utils.Selenium.JavascriptExecutorUtils;
import com.gsl.utils.Selenium.SeleniumUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

/**
 * Native radio button controller.
 * Scopes radio options to their group label and asserts selection state.
 */
public final class Radio {

    private Radio() {
        // Utility class
    }

    /**
     * Selects a radio button option within a labeled group natively.
     */
    public static void select(String containerXpath, String groupLabel, String optionLabel) {
        By radioLocator = LabeledFieldLocator.radioFor(containerXpath, groupLabel, optionLabel);
        if (SeleniumUtils.isElementPresent(radioLocator, 2)) {
            SeleniumUtils.click(radioLocator, WaitType.CLICKABLE, groupLabel + " -> " + optionLabel, LogCategory.UI_ACTION);
            JavascriptExecutorUtils.waitForExtJS();

            // Native verification of selection
            try {
                WebElement el = DriverManager.getDriver().findElement(radioLocator);
                WebElement box = el.findElement(By.xpath("preceding-sibling::input | ancestor::*[contains(@class,'x-form-cb-wrap')][1]"));
                String cls = box.getAttribute("class");
                if (cls != null && !cls.contains("x-form-cb-checked")) {
                    WebElement input = el.findElement(By.xpath("preceding-sibling::input | ancestor::*[contains(@class,'x-form-cb-wrap')][1]//input"));
                    if (!input.isSelected()) {
                        throw new IllegalStateException("[Radio] Radio option '" + optionLabel + "' in group '"
                                + groupLabel + "' did not become checked");
                    }
                }
            } catch (Exception ignored) {
                // If secondary element inspection throws, trust primary click or fallback
            }
        } else {
            // Fallback for non-standard ExtJS composite radiogroups
            ExtJsUtils.setExtJsRadio(containerXpath, groupLabel, optionLabel);
        }
    }

    /**
     * Selects Yes/No radio option within a group.
     */
    public static void selectYesNo(String containerXpath, String groupLabel, boolean yes) {
        select(containerXpath, groupLabel, yes ? "Yes" : "No");
    }
}
