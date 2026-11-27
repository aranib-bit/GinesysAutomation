package com.gsl.pages.pagecomponent.Common.subledger;

import com.gsl.driver.DriverManager;
import com.gsl.enums.LogCategory;
import com.gsl.enums.SubLedgerDomain;
import com.gsl.enums.WaitType;
import com.gsl.reports.ReportLogger;
import com.gsl.utils.Selenium.ActionUtils;
import com.gsl.utils.Selenium.SeleniumUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;

/**
 * Common header panel for Sub-Ledger windows containing ID, Name, and Alias fields.
 * Adapts field label matching based on the active {@link SubLedgerDomain}.
 */
public class SubLedgerHeaderPanel {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    private final SubLedgerDomain domain;
    private final By idInput;
    private final By nameInput;
    private final By aliasInput;

    public SubLedgerHeaderPanel(SubLedgerDomain domain) {
        this.domain = domain != null ? domain : SubLedgerDomain.VENDOR;
        this.idInput = By.xpath(WINDOW_CONTAINER + "//label[.//span[contains(normalize-space(),'"
                + this.domain.getIdFieldLabel() + "')]]/following-sibling::div//input");
        this.nameInput = By.xpath(WINDOW_CONTAINER + "//label[.//span[(contains(normalize-space(),'"
                + this.domain.getNameFieldLabel() + ":') or contains(normalize-space(),'" + this.domain.getNameFieldLabel() + "')) and not(contains(normalize-space(),'Class')) and not(contains(normalize-space(),'Transporter')) and not(contains(normalize-space(),'Bank')) and not(contains(normalize-space(),'Contact')) and not(contains(normalize-space(),'Brand')) and not(contains(normalize-space(),'Owner'))]]/following-sibling::div//input");
        this.aliasInput = By.xpath(WINDOW_CONTAINER + "//label[.//span[contains(normalize-space(),'"
                + com.gsl.pages.enums.master.SubLedgerFieldLabel.ALIAS.label() + "')]]/following-sibling::div//input");
    }

    public SubLedgerHeaderPanel setSubLedgerId(String id) {
        if (id != null && !id.isBlank()) {
            typeIntoField(idInput, domain.getIdFieldLabel(), id);
        }
        return this;
    }

    public SubLedgerHeaderPanel setName(String name) {
        if (name != null && !name.isBlank()) {
            typeIntoField(nameInput, domain.getNameFieldLabel(), name);
        }
        return this;
    }

    public SubLedgerHeaderPanel setAlias(String alias) {
        if (alias != null && !alias.isBlank()) {
            typeIntoField(aliasInput, "Alias", alias);
        }
        return this;
    }

    private void typeIntoField(By locator, String fieldName, String value) {
        if (value == null) return;
        SeleniumUtils.click(locator, WaitType.CLICKABLE, fieldName, LogCategory.UI_ACTION);
        WebElement input = DriverManager.getDriver().findElement(locator);
        new Actions(DriverManager.getDriver())
                .sendKeys(input, Keys.END)
                .keyDown(Keys.SHIFT).sendKeys(Keys.HOME).keyUp(Keys.SHIFT)
                .sendKeys(value)
                .sendKeys(Keys.TAB)
                .perform();
        String actual = input.getAttribute("value");
        ReportLogger.fieldEntry(fieldName + " filled with input value: '" + value + "' (actual in DOM: '" + actual + "')");
    }
}
