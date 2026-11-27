package com.gsl.pages.pagecomponent.Common.subledger;

import com.gsl.constants.FrameworkConstants;
import com.gsl.enums.LogCategory;
import com.gsl.enums.SubLedgerDomain;
import com.gsl.enums.WaitType;
import com.gsl.pages.VerifiablePage;
import com.gsl.reports.ReportLogger;
import com.gsl.utils.Selenium.JavascriptExecutorUtils;
import com.gsl.utils.Selenium.SeleniumUtils;
import org.openqa.selenium.By;

import java.util.function.Supplier;

/**
 * Common list-page facade base shared across all Sub-Ledger list pages
 * (Vendor in Procurement, Sub Ledger - Others and Employees in Finance, Customer in Sales).
 *
 * <p>Parallels {@link com.gsl.pages.pagecomponent.Finance.Operations.Common.VoucherListPageBase}.
 *
 * @param <TAddPage> the domain's Add/Edit page type returned by {@link #clickAdd()}
 * @param <TSelf>    the concrete subclass for fluent returns
 */
public abstract class SubLedgerListPageBase<
        TAddPage extends SubLedgerMasterWindow,
        TSelf extends SubLedgerListPageBase<TAddPage, TSelf>>
        implements VerifiablePage {

    protected final SubLedgerDomain domain;
    protected final Supplier<TAddPage> addPageSupplier;

    protected final By pageHeaderLocator;
    protected final By addButtonLocator;

    protected SubLedgerListPageBase(SubLedgerDomain domain, Supplier<TAddPage> addPageSupplier) {
        this.domain = domain;
        this.addPageSupplier = addPageSupplier;
        this.pageHeaderLocator = By.xpath("//div[contains(@class,'pageheader')]//span[contains(text(),'"
                + domain.getListPageHeader() + "') or contains(text(),'Sub Ledger')]");
        this.addButtonLocator = com.gsl.pages.enums.CommonButton.ADD.locator();
    }

    public SubLedgerDomain getDomain() {
        return domain;
    }

    @Override
    public void verifyOnThisPage() {
        if (!SeleniumUtils.isElementPresent(pageHeaderLocator, 5)) {
            if (!SeleniumUtils.isElementPresent(addButtonLocator, 3)) {
                throw new IllegalStateException("Not on " + domain.getDisplayName()
                        + " List Page: Page Header and Add button not found");
            }
        }
        ReportLogger.info(LogCategory.VALIDATION, "Verified on " + domain.getDisplayName() + " List Page");
    }

    public TAddPage clickAdd() {
        SeleniumUtils.click(addButtonLocator, WaitType.CLICKABLE, "Add " + domain.getDisplayName(), LogCategory.UI_ACTION);
        SeleniumUtils.elementDisappear(FrameworkConstants.getLoadingMask(), "Loading Mask");
        JavascriptExecutorUtils.waitForPageLoad();
        JavascriptExecutorUtils.waitForExtJS();
        return addPageSupplier.get();
    }
}
