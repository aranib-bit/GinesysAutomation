package com.gsl.utils.Selenium.field;

import com.gsl.enums.LogCategory;
import com.gsl.enums.WaitType;
import com.gsl.utils.Selenium.ActionUtils;
import com.gsl.utils.Selenium.JavascriptExecutorUtils;
import com.gsl.utils.Selenium.SeleniumUtils;
import org.openqa.selenium.By;

/**
 * Native text field controller.
 * Handles click, clear, text entry, and value read-back verification.
 */
public final class TextField {

    private final By locator;
    private final String label;

    public TextField(By locator, String label) {
        this.locator = locator;
        this.label = label != null ? label : "Text Field";
    }

    public static TextField of(String containerXpath, String label) {
        return new TextField(LabeledFieldLocator.inputFor(containerXpath, label), label);
    }

    public static TextField of(By locator, String label) {
        return new TextField(locator, label);
    }

    public static void set(By locator, String label, String value) {
        new TextField(locator, label).set(value);
    }

    public static void set(String containerXpath, String label, String value) {
        new TextField(LabeledFieldLocator.inputFor(containerXpath, label), label).set(value);
    }

    /**
     * Enters the text value natively and asserts that the field commits the entered value.
     */
    public void set(String value) {
        if (value == null) {
            return;
        }

        try {
            org.openqa.selenium.WebElement el = com.gsl.driver.DriverManager.getDriver().findElement(locator);
            if (el.getAttribute("readonly") != null || !el.isEnabled()) {
                com.gsl.utils.Log.warn("[TextField] Field '{}' is read-only or disabled. Skipping text entry.", label);
                return;
            }
        } catch (Exception ignored) {
        }

        SeleniumUtils.click(locator, WaitType.CLICKABLE, label, LogCategory.UI_ACTION);
        SeleniumUtils.clear(locator, label);

        if (!value.isEmpty()) {
            ActionUtils.sendKeys(locator, value);
        }

        JavascriptExecutorUtils.waitForExtJS();

        String shown = getText();
        if (shown != null && !shown.trim().equals(value.trim()) && !shown.trim().equalsIgnoreCase(value.trim())) {
            throw new IllegalStateException("[TextField] Field '" + label + "' commit mismatch! Expected: '"
                    + value + "', but field shows: '" + shown + "'");
        }
    }

    /**
     * Reads back the current input value.
     */
    public String getText() {
        return SeleniumUtils.getAttribute(locator, "value", label);
    }
}
