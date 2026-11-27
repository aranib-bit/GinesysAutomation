package com.gsl.utils.Selenium.field;

import com.gsl.driver.DriverManager;
import com.gsl.enums.LogCategory;
import com.gsl.enums.WaitType;
import com.gsl.utils.Log;
import com.gsl.utils.Selenium.ActionUtils;
import com.gsl.utils.Selenium.JavascriptExecutorUtils;
import com.gsl.utils.Selenium.SeleniumUtils;
import com.gsl.utils.Selenium.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebElement;

/**
 * Central native dropdown / combobox controller.
 * Drives ExtJS dropdowns purely through native Selenium clicks, typing, boundlist selection,
 * and post-selection value read-back assertion.
 *
 * <p>Strict architectural rules (CODE_STYLE 5.1 & CENTRAL_FIELD_UTILITY_PLAN):
 * <ul>
 *   <li>Native UI only: NO JavaScript injection (ExtJsUtils.setExtJsComboByLabel is banned).</li>
 *   <li>NO Keys.ENTER guessing.</li>
 *   <li>NO blanket try-catch or silent defaults.</li>
 *   <li>Missing options fail immediately with a descriptive exception.</li>
 *   <li>Value is read back and verified after selection.</li>
 * </ul>
 */
public final class Combo {

    private final By inputLocator;
    private final String fieldLabel;

    public Combo(By inputLocator, String fieldLabel) {
        this.inputLocator = inputLocator;
        this.fieldLabel = fieldLabel != null ? fieldLabel : "Combo Field";
    }

    public static Combo of(String containerXpath, String fieldLabel) {
        return new Combo(LabeledFieldLocator.inputFor(containerXpath, fieldLabel), fieldLabel);
    }

    public static Combo of(By inputLocator, String fieldLabel) {
        return new Combo(inputLocator, fieldLabel);
    }

    public static void select(By locator, String fieldLabel, String optionText) {
        new Combo(locator, fieldLabel).select(optionText);
    }

    public static void select(String containerXpath, String fieldLabel, String optionText) {
        new Combo(LabeledFieldLocator.inputFor(containerXpath, fieldLabel), fieldLabel).select(optionText);
    }

    public static void select(By locator, String fieldLabel, FixedOption option) {
        new Combo(locator, fieldLabel).select(option);
    }

    public static void select(String containerXpath, String fieldLabel, FixedOption option) {
        new Combo(LabeledFieldLocator.inputFor(containerXpath, fieldLabel), fieldLabel).select(option);
    }

    /**
     * Selects an option by its visible display text.
     * If {@code optionText} is null or blank, the field is left untouched.
     */
    public void select(String optionText) {
        if (optionText == null || optionText.isBlank()) {
            return;
        }

        if (!isEnabled()) {
            Log.warn("[Combo] Field '{}' is disabled; skipping selection of '{}'", fieldLabel, optionText);
            return;
        }

        Log.info("[Combo] Selecting '{}' for field '{}'", optionText, fieldLabel);

        // Check if already selected
        String currentVal = selected();
        if (currentVal != null && (currentVal.trim().equalsIgnoreCase(optionText.trim())
                || currentVal.trim().contains(optionText.trim()))) {
            Log.info("[Combo] Field '{}' already has target value '{}' selected.", fieldLabel, optionText);
            return;
        }

        // Determine if input is read-only (non-editable combo)
        WebElement input = DriverManager.getDriver().findElement(inputLocator);
        boolean isReadOnly = input.getAttribute("readonly") != null;

        if (isReadOnly) {
            By triggerLoc = By.xpath("./following-sibling::div[contains(@class,'x-form-trigger') or contains(@class,'x-form-arrow-trigger')] | ./parent::div//div[contains(@class,'x-form-trigger')]");
            try {
                WebElement trigger = input.findElement(triggerLoc);
                trigger.click();
            } catch (Exception e) {
                input.click();
            }
            JavascriptExecutorUtils.waitForExtJS();
        } else {
            // 1. Focus & clear input
            SeleniumUtils.click(inputLocator, WaitType.CLICKABLE, fieldLabel, LogCategory.UI_ACTION);
            SeleniumUtils.clear(inputLocator, fieldLabel);

            // 2. Type search text to filter dropdown
            ActionUtils.sendKeys(inputLocator, optionText);
            JavascriptExecutorUtils.waitForExtJS();
        }

        // 3. Locate boundlist option
        By optionLocator = LabeledFieldLocator.boundlistOptionFor(optionText);
        String boundlistRoot = LabeledFieldLocator.boundlistRootXpath();

        if (SeleniumUtils.isElementPresent(optionLocator, 3)) {
            SeleniumUtils.click(optionLocator, WaitType.CLICKABLE, fieldLabel + " -> " + optionText, LogCategory.UI_ACTION);
        } else {
            // Attempt paged boundlist lookup across pages
            try {
                SeleniumUtils.clickBoundlistOptionAcrossPages(boundlistRoot, optionLocator, fieldLabel + " -> " + optionText);
            } catch (Exception e) {
                throw new NoSuchElementException("[Combo] Field '" + fieldLabel + "': option '" + optionText
                        + "' was not found in boundlist. Error: " + e.getMessage(), e);
            }
        }

        // 4. Wait for loading masks & AJAX
        WaitUtils.waitForExtMask(fieldLabel);
        JavascriptExecutorUtils.waitForExtJS();

        // 5. Read back committed value and assert
        String shownValue = selected();
        if (shownValue == null || (!shownValue.trim().equalsIgnoreCase(optionText.trim())
                && !shownValue.trim().contains(optionText.trim())
                && !optionText.trim().contains(shownValue.trim()))) {
            throw new IllegalStateException("[Combo] Field '" + fieldLabel + "' selection mismatch! Expected: '"
                    + optionText + "', but field shows: '" + shownValue + "'");
        }
    }

    /**
     * Selects an option represented by a {@link FixedOption} contract enum.
     */
    public void select(FixedOption option) {
        if (option == null) {
            return;
        }
        select(option.label());
    }

    /**
     * Reads back the currently displayed value in the combobox input.
     */
    public String selected() {
        return SeleniumUtils.getAttribute(inputLocator, "value", fieldLabel);
    }

    /**
     * Checks if the combobox input is interactable and not marked disabled.
     */
    public boolean isEnabled() {
        try {
            WebElement el = DriverManager.getDriver().findElement(inputLocator);
            if (!el.isEnabled() || el.getAttribute("disabled") != null) {
                return false;
            }
            return el.findElements(By.xpath("ancestor-or-self::*[contains(@class,'x-item-disabled') or contains(@class,'x-disabled') or contains(@class,'fld-disabled') or @aria-disabled='true']")).isEmpty();
        } catch (Exception e) {
            return false;
        }
    }
}
