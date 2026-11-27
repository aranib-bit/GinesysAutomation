package com.gsl.pages.pagecomponent.Finance.Operations.Common.columnfilter;

import com.gsl.pages.enums.Finance.Operations.Common.IVoucherListColumn;
import com.gsl.pages.pagecomponent.Finance.Operations.Common.GridColumnMenu;
import com.gsl.utils.Log;
import com.gsl.utils.Selenium.ActionUtils;
import com.gsl.utils.Selenium.WaitUtils;
import com.gsl.utils.list.ColumnOperation;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;

import java.util.List;

/**
 * Drives a number filter flyout: three fields (greater than / less than / equals), one used per operation. Like the text
 * flyout, it collapses if the pointer leaves it, so the pointer is moved into the field before typing, and the whole
 * open-and-type sequence is retried once if the flyout closed underneath it.
 */
final class NumberFlyout {

    private static final int ATTEMPTS = 2;
    private static final int VISIBLE_TIMEOUT_SECONDS = 4;

    private NumberFlyout() {
    }

    static void apply(IVoucherListColumn column, ColumnOperation.Number op, List<String> trail) {
        By field = FilterFlyoutDom.numberInput(op.op());
        RuntimeException last = null;
        for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
            try {
                FilterFlyoutDom.Kind kind = FilterFlyoutDom.openFiltersFlyout(column);
                trail.add("opened Filters flyout (kind " + kind + ")");
                if (kind != FilterFlyoutDom.Kind.NUMBER) {
                    throw new OperationFailure(OperationResult.Reason.TYPE_MISMATCH,
                            "the Filters flyout of [" + column.headerText() + "] is a " + kind + " flyout, not a number flyout");
                }
                WaitUtils.untilVisible(field, VISIBLE_TIMEOUT_SECONDS);
                ActionUtils.moveToElement(field);
                WebElement input = WaitUtils.untilVisible(field, VISIBLE_TIMEOUT_SECONDS);
                input.clear();
                input.sendKeys(op.value().toPlainString());
                input.sendKeys(Keys.ENTER);
                trail.add("typed " + op.value().toPlainString() + " into the " + op.op() + " field and pressed Enter");
                FilterFlyoutDom.settle(column.headerText() + "_NUMBER_COMMIT");
                return;
            } catch (OperationFailure f) {
                throw f;
            } catch (RuntimeException e) {
                last = e;
                Log.warn("[NumberFlyout] {} attempt {}/{} failed ({}) — reopening", column.headerText(), attempt, ATTEMPTS, e.getClass().getSimpleName());
                trail.add("attempt " + attempt + " failed: " + e.getClass().getSimpleName());
                GridColumnMenu.closeAnyOpenMenu();
            }
        }
        throw last;
    }
}
