package com.gsl.pages.pagecomponent.Finance.Operations.Common.columnfilter;

import com.gsl.utils.list.ColumnOperation;
import com.gsl.driver.DriverManager;
import com.gsl.enums.WaitType;
import com.gsl.pages.enums.Finance.Operations.Common.IVoucherListColumn;
import com.gsl.utils.Selenium.ActionUtils;
import com.gsl.utils.Selenium.SeleniumUtils;
import com.gsl.utils.list.CalendarMath;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.time.YearMonth;
import java.util.List;

/**
 * Drives a date filter flyout: hover After / Before / On, move the calendar to the month with its Next / Previous
 * arrows, click the day. The picker labels day cells "November 05" (no year), so the month shown is read from its header.
 */
final class DateFlyout {

    private static final int STEP_TIMEOUT_SECONDS = 4;
    /** The month-by-month walk is bounded so a picker that never moves cannot loop forever. */
    private static final int MAX_MONTH_STEPS = 240;

    private DateFlyout() {
    }

    static void apply(IVoucherListColumn column, ColumnOperation.Date op, List<String> trail) {
        FilterFlyoutDom.Kind kind = FilterFlyoutDom.openFiltersFlyout(column);
        trail.add("opened Filters flyout (kind " + kind + ")");
        if (kind != FilterFlyoutDom.Kind.DATE) {
            throw new OperationFailure(OperationResult.Reason.TYPE_MISMATCH,
                    "the Filters flyout of [" + column.headerText() + "] is a " + kind + " flyout, not a date flyout");
        }

        ActionUtils.moveToElement(FilterFlyoutDom.dateOption(op.op()));
        trail.add("hovered " + op.op());
        waitFor(() -> FilterFlyoutDom.visibleDatePickerId() != null,
                OperationResult.Reason.OPTION_NOT_OFFERED, "no date picker opened for " + op.op());
        final String picker = FilterFlyoutDom.visibleDatePickerId();

        YearMonth target = YearMonth.from(op.date());
        for (int step = 0; step < MAX_MONTH_STEPS; step++) {
            YearMonth shown = CalendarMath.parseHeader(
                    monthHeader(picker));
            int move = CalendarMath.monthsToMove(shown, target);
            if (move == 0) {
                break;
            }
            String before = monthHeader(picker);
            SeleniumUtils.clickWithStaleRetry(move > 0 ? FilterFlyoutDom.pickerNext(picker) : FilterFlyoutDom.pickerPrev(picker),
                    WaitType.CLICKABLE, column.headerText() + "_CALENDAR_" + (move > 0 ? "NEXT" : "PREV"));
            waitFor(() -> !before.equals(monthHeader(picker)),
                    OperationResult.Reason.VALUE_REJECTED, "the calendar did not leave " + before);
        }
        String shownNow = monthHeader(picker);
        if (!CalendarMath.parseHeader(shownNow).equals(target)) {
            throw new OperationFailure(OperationResult.Reason.VALUE_REJECTED,
                    "could not move the calendar to " + target + " (it shows " + shownNow + ")");
        }
        trail.add("calendar at " + shownNow);

        By day = FilterFlyoutDom.pickerDay(picker, CalendarMath.cellLabel(op.date()));
        if (DriverManager.getDriver().findElements(day).isEmpty()) {
            throw new OperationFailure(OperationResult.Reason.OPTION_NOT_OFFERED,
                    "the calendar has no active day cell " + CalendarMath.cellLabel(op.date()) + " in " + shownNow);
        }
        SeleniumUtils.clickWithStaleRetry(day, WaitType.CLICKABLE, column.headerText() + "_CALENDAR_DAY");
        trail.add("clicked " + CalendarMath.cellLabel(op.date()));
        FilterFlyoutDom.settle(column.headerText() + "_DATE_COMMIT");
    }

    /** The month the picker shows, read from the DOM text (getText is blank while the picker animates in). */
    private static String monthHeader(String picker) {
        try {
            return new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(STEP_TIMEOUT_SECONDS)).until(d -> {
                List<org.openqa.selenium.WebElement> found = d.findElements(FilterFlyoutDom.pickerMonthText(picker));
                String text = found.isEmpty() ? null : found.get(0).getAttribute("textContent");
                return text == null || text.isBlank() ? null : text.trim();
            });
        } catch (org.openqa.selenium.TimeoutException e) {
            throw new OperationFailure(OperationResult.Reason.VALUE_REJECTED, "the date picker shows no month header");
        }
    }

    private static void waitFor(java.util.function.BooleanSupplier condition, OperationResult.Reason reason, String message) {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(STEP_TIMEOUT_SECONDS)).until(d -> condition.getAsBoolean());
        } catch (org.openqa.selenium.TimeoutException e) {
            throw new OperationFailure(reason, message);
        }
    }
}
