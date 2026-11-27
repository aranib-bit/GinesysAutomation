package com.gsl.pages.Finance.Setup;

import com.gsl.enums.LogCategory;
import com.gsl.enums.WaitType;
import com.gsl.pages.VerifiablePage;
import com.gsl.pages.enums.CommonButton;
import com.gsl.reports.ReportLogger;
import com.gsl.utils.Selenium.JavascriptExecutorUtils;
import com.gsl.utils.Selenium.SeleniumUtils;
import com.gsl.utils.Selenium.WaitUtils;
import org.openqa.selenium.By;

/**
 * List page for Finance -> Setup -> Chart of Accounts -> Ledger.
 */
public class LedgerListPage implements VerifiablePage {

    private static final class Loc {
        private static final By ADD_BTN = By.xpath("//span[normalize-space()='" + CommonButton.ADD.label() + "']");
    }

    @Override
    public void verifyOnThisPage() {
        if (!SeleniumUtils.isElementPresent(Loc.ADD_BTN, 10)) {
            throw new IllegalStateException("Expected Ledger List Page (Add button not found).");
        }
        ReportLogger.info(LogCategory.VALIDATION, "Verified on Finance -> Ledger List Page");
    }

    public LedgerAdd clickAdd() {
        SeleniumUtils.click(Loc.ADD_BTN, WaitType.CLICKABLE, "Add Ledger", LogCategory.UI_ACTION);
        WaitUtils.waitForExtMask("Open Add Ledger");
        JavascriptExecutorUtils.waitForExtJS();
        LedgerAdd addPage = new LedgerAdd();
        addPage.verifyOnThisPage();
        return addPage;
    }
}
