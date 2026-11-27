package com.gsl.pages.pagecomponent.Finance.Operations.Common.columnfilter;

import com.gsl.utils.list.ColumnOperation;
import com.gsl.driver.DriverManager;
import com.gsl.pages.enums.Finance.Operations.Common.GridColumnMenuItem;
import com.gsl.pages.enums.Finance.Operations.Common.IVoucherListColumn;
import com.gsl.pages.pagecomponent.Finance.Operations.Common.GridColumnMenu;
import com.gsl.utils.Selenium.ActionUtils;
import com.gsl.utils.Selenium.JavascriptExecutorUtils;
import com.gsl.utils.Selenium.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Everything the column-filter flyouts share: how to open a column's "Filters" flyout, how to tell which kind it is
 * from the markup (the app decides the kind per column — e.g. Release Status is a status in our enums but a text
 * flyout on screen), and the locators the individual flyouts use. Markup facts here come from a live capture of the AP
 * list (staging, 2026-11-05): the Filters flyout is the last open {@code x-menu}; its kind shows in what it holds.
 */
final class FilterFlyoutDom {

    /** What a column's Filters flyout offers. */
    enum Kind { TEXT, NUMBER, DATE, CHOICE, UNKNOWN }

    private static final int OPEN_TIMEOUT_SECONDS = 4;

    private FilterFlyoutDom() {
    }

    /** The open menus, deepest last: top-level column menu, Filters flyout, and (dates) the picker menu. */
    private static final String OPEN_MENUS_JS =
            "var menus=[].slice.call(document.querySelectorAll('div.x-menu')).filter(function(m){"
            + "return m.getAttribute('aria-hidden')==='false' && m.offsetWidth>0;});";

    /** Classifies the Filters flyout (the LAST open menu — the top-level menu's own "Filters" item is also a checkbox item). */
    static Kind detect() {
        Object kind = ((JavascriptExecutor) DriverManager.getDriver()).executeScript(
                OPEN_MENUS_JS
                // the Filters flyout is the SECOND open menu (the first is the column menu, whose own "Filters" entry is a checkbox item)
                + "if(menus.length<2){return 'UNKNOWN';}var m=menus[menus.length-1];"
                + "if(m.querySelector(\"input[placeholder='Enter Number...']\")){return 'NUMBER';}"
                + "if(m.querySelector(\"input[placeholder='Contains anywhere...']\")){return 'TEXT';}"
                + "if(m.querySelector(\"a[aria-label='After submenu']\")){return 'DATE';}"
                + "if(m.querySelector(\"a[role='menuitemcheckbox']\")){return 'CHOICE';}"
                + "return 'UNKNOWN';");
        return Kind.valueOf(String.valueOf(kind));
    }

    /** Opens the column's header menu, hovers "Filters" and waits until the flyout shows something recognisable. */
    static Kind openFiltersFlyout(IVoucherListColumn column) {
        GridColumnMenu.openColumnMenu(column);
        ActionUtils.moveToElement(GridColumnMenuItem.FILTERS.locator());
        try {
            return new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(OPEN_TIMEOUT_SECONDS))
                    .until(d -> {
                        Kind k = detect();
                        return k == Kind.UNKNOWN ? null : k;
                    });
        } catch (org.openqa.selenium.TimeoutException e) {
            return Kind.UNKNOWN;
        }
    }

    /** Lets the grid finish the reload a filter change triggers. */
    static void settle(String label) {
        JavascriptExecutorUtils.waitForExtJS();
        WaitUtils.waitForExtMaskBestEffort(label);
    }

    // ── locators (anchored on roles/text/classes, no positional indexes) ──────────────

    private static final String LAST_OPEN_MENU =
            "(//div[contains(concat(' ', normalize-space(@class), ' '), ' x-menu ')][@aria-hidden='false'])[last()]";

    /** A checkbox entry of the choice flyout (not a submenu entry), by its label. */
    static By choiceItem(String label) {
        return By.xpath(LAST_OPEN_MENU + "//a[@role='menuitemcheckbox' and not(@aria-haspopup)]"
                + "[.//span[normalize-space()=" + quote(label) + "]]");
    }

    /** All checkbox entries of the choice flyout. */
    static By allChoiceItems() {
        return By.xpath(LAST_OPEN_MENU + "//a[@role='menuitemcheckbox' and not(@aria-haspopup)]");
    }

    /** The After / Before / On entry of the date flyout. */
    static By dateOption(ColumnOperation.DateOp op) {
        String label = switch (op) {
            case AFTER -> "After";
            case BEFORE -> "Before";
            case ON -> "On";
        };
        return By.xpath(LAST_OPEN_MENU + "//a[@aria-label='" + label + " submenu']");
    }

    /** Id of the date picker that is actually on screen (hidden pickers of the other options stay in the DOM), or {@code null}. */
    static String visibleDatePickerId() {
        Object id = ((JavascriptExecutor) DriverManager.getDriver()).executeScript(
                // ExtJS hides a stale picker with visibility:hidden (it keeps its size), so also require its own menu to be open and shown
                "var p=[].slice.call(document.querySelectorAll('div.x-datepicker')).filter(function(e){"
                + "var m=e.closest('div.x-menu');"
                + "return e.offsetWidth>0 && m!==null && m.getAttribute('aria-hidden')==='false'"
                + " && getComputedStyle(m).visibility!=='hidden' && getComputedStyle(e).visibility!=='hidden';});"
                + "return p.length?p[p.length-1].id:null;");
        return id == null ? null : String.valueOf(id);
    }

    static By pickerMonthText(String pickerId) {
        return By.xpath(datePickerXpath(pickerId) + "//div[contains(@class,'x-datepicker-month')]//span[@data-ref='btnInnerEl']");
    }

    static By pickerPrev(String pickerId) {
        return By.xpath(datePickerXpath(pickerId) + "//div[contains(@class,'x-datepicker-prev')]");
    }

    static By pickerNext(String pickerId) {
        return By.xpath(datePickerXpath(pickerId) + "//div[contains(@class,'x-datepicker-next')]");
    }

    /** A day cell of the month shown (adjacent-month days lack the {@code x-datepicker-active} class). */
    static By pickerDay(String pickerId, String cellLabel) {
        return By.xpath(datePickerXpath(pickerId) + "//td[contains(@class,'x-datepicker-active')][@aria-label=" + quote(cellLabel) + "]");
    }

    /** The number input of the gt / lt / eq field of a number flyout. */
    static By numberInput(ColumnOperation.NumberOp op) {
        String icon = switch (op) {
            case GREATER_THAN -> "gt";
            case LESS_THAN -> "lt";
            case EQUALS -> "eq";
        };
        return By.xpath(LAST_OPEN_MENU + "//div[contains(@class,'x-field')][.//label[contains(@class,'x-grid-filters-" + icon + "')]]"
                + "//input[@placeholder='Enter Number...']");
    }

    private static String datePickerXpath(String pickerId) {
        return "//div[@id=" + quote(pickerId) + "]";
    }

    private static String quote(String s) {
        return s.contains("'") ? "concat('" + s.replace("'", "',\"'\",'") + "')" : "'" + s + "'";
    }
}
