package com.gsl.pages.pagecomponent.Common.subledger;

import com.gsl.constants.FrameworkConstants;
import com.gsl.enums.LogCategory;
import com.gsl.enums.WaitType;
import com.gsl.pages.Common.DocumentMessageBox;
import com.gsl.pages.enums.CommonButton;
import com.gsl.utils.Selenium.JavascriptExecutorUtils;
import com.gsl.utils.Selenium.SeleniumUtils;
import org.openqa.selenium.By;

/**
 * Common footer buttons (Save and Close) and base window container locator
 * for all Sub-Ledger master creation windows (Vendor, Sub Ledger - Others,
 * Sub Ledger - Employees, Customer).
 */
public class SubLedgerFooterBase {

    /**
     * Active modal window locator matching Vendor, Sub Ledger (Others/Employees),
     * and Customer windows in either Add or Edit mode.
     */
    public static final String WINDOW_CONTAINER =
            "//div[contains(@class,'x-window') and not(contains(@class,'x-hidden-offsets')) and not(contains(@class,'x-hide-offsets')) and not(contains(@style,'display: none'))]"
            + "[.//div[contains(@class,'x-window-header')]//*[contains(text(),'Vendor') or contains(text(),'Sub Ledger') or contains(text(),'Customer') or contains(text(),'Sub-Ledger') or contains(text(),'Channel')]"
            + " or .//*[normalize-space()='Add Vendor' or normalize-space()='Add Sub Ledger' or normalize-space()='Add Customer' or normalize-space()='Add: Channel']]";

    public static final class Loc {
        public static final By SAVE_BUTTON = CommonButton.SAVE.scopedLocator(WINDOW_CONTAINER);
        public static final By CLOSE_BUTTON = CommonButton.CLOSE.scopedLocator(WINDOW_CONTAINER);
    }

    public void clickSave() {
        // Native click on Save button directly triggers focus blur on any active input
        SeleniumUtils.click(Loc.SAVE_BUTTON, WaitType.CLICKABLE, "Save Sub-Ledger", LogCategory.UI_ACTION);
        SeleniumUtils.elementDisappear(FrameworkConstants.getLoadingMask(), "Loading Mask");
        JavascriptExecutorUtils.waitForPageLoad();
        JavascriptExecutorUtils.waitForExtJS();
    }

    public DocumentMessageBox clickClose() {
        SeleniumUtils.click(Loc.CLOSE_BUTTON, WaitType.CLICKABLE, "Close Sub-Ledger", LogCategory.UI_ACTION);
        SeleniumUtils.elementDisappear(FrameworkConstants.getLoadingMask(), "Loading Mask");
        return new DocumentMessageBox();
    }
}
