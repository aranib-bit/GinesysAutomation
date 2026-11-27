package com.gsl.utils.Selenium.field;

import com.gsl.driver.DriverManager;
import com.gsl.enums.LogCategory;
import com.gsl.enums.WaitType;
import com.gsl.utils.Selenium.JavascriptExecutorUtils;
import com.gsl.utils.Selenium.SeleniumUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

/**
 * Native checkbox controller.
 * Clicks natively and asserts target checked/unchecked state.
 */
public final class Checkbox {

    private final By locator;
    private final String label;

    public Checkbox(By locator, String label) {
        this.locator = locator;
        this.label = label != null ? label : "Checkbox";
    }

    public static Checkbox of(String containerXpath, String label) {
        return new Checkbox(LabeledFieldLocator.checkboxFor(containerXpath, label), label);
    }

    public static Checkbox of(By locator, String label) {
        return new Checkbox(locator, label);
    }

    public static void set(By locator, String label, boolean checked) {
        new Checkbox(locator, label).set(checked);
    }

    public static void set(String containerXpath, String label, boolean checked) {
        new Checkbox(LabeledFieldLocator.checkboxFor(containerXpath, label), label).set(checked);
    }

    /**
     * Sets the checkbox to the desired state and verifies commitment.
     */
    public void set(boolean targetState) {
        boolean currentState = isChecked();
        if (currentState != targetState) {
            SeleniumUtils.click(locator, WaitType.CLICKABLE, label + " -> " + targetState, LogCategory.UI_ACTION);
            JavascriptExecutorUtils.waitForExtJS();
            boolean afterState = isChecked();
            if (afterState != targetState) {
                throw new IllegalStateException("[Checkbox] Checkbox '" + label + "' expected state: "
                        + targetState + ", but found: " + afterState);
            }
        }
    }

    /**
     * Reads whether the checkbox is currently checked.
     */
    public boolean isChecked() {
        try {
            WebElement el = DriverManager.getDriver().findElement(locator);
            // 1. Check if element itself or any ancestor has x-form-cb-checked or x-form-checked
            if (!el.findElements(By.xpath("ancestor-or-self::*[contains(@class,'x-form-cb-checked') or contains(@class,'x-form-checked')]")).isEmpty()) {
                return true;
            }
            // 2. Check input element isSelected, aria-checked, or checked attribute
            try {
                WebElement input = "input".equalsIgnoreCase(el.getTagName()) ? el :
                        el.findElement(By.xpath("ancestor-or-self::*[contains(@class,'x-field') or contains(@class,'x-form-item')][1]//input"));
                if (input.isSelected() || "true".equalsIgnoreCase(input.getAttribute("aria-checked")) || input.getAttribute("checked") != null) {
                    return true;
                }
                String inputCls = input.getAttribute("class");
                if (inputCls != null && inputCls.contains("x-form-cb-checked")) {
                    return true;
                }
            } catch (Exception ignored) {
                // fall through
            }
            return el.isSelected();
        } catch (Exception e) {
            return false;
        }
    }
}
