package com.gsl.pages.pagecomponent.Finance.Operations.Common.columnfilter;

import com.gsl.utils.list.ColumnOperation;
import com.gsl.exceptions.LoaderStillInProgressException;
import com.gsl.exceptions.UnexpectedPopupException;
import com.gsl.pages.enums.Finance.Operations.Common.FilterMatchMode;
import com.gsl.pages.enums.Finance.Operations.Common.IVoucherListColumn;
import com.gsl.pages.pagecomponent.Finance.Operations.Common.GridColumnMenu;
import com.gsl.utils.Log;
import org.openqa.selenium.ElementClickInterceptedException;

import java.util.ArrayList;
import java.util.List;

/**
 * The one entry point for filtering a list column: the caller names the column and describes the operation
 * ({@link ColumnOperation}: text, date, number or checkbox choices); this opens the right flyout, performs it and
 * returns an {@link OperationResult} — success, or a typed reason with the step trail. It never throws for an
 * operation that could not be done; callers assert, report, or call {@link OperationResult#orThrow()}.
 *
 * <p>The flyout kind is read from the live markup, not from our column enums, because the app decides it per column.
 * New flyout kinds plug in as one more driver class next to {@link DateFlyout}.
 */
public final class ListColumnOperations {

    private ListColumnOperations() {
    }

    /** Performs {@code operation} on {@code column}'s header-menu filter and records it in the Extent report (when a test is running). */
    public static OperationResult apply(IVoucherListColumn column, ColumnOperation operation) {
        OperationResult result = perform(column, operation);
        result = withApplicationDialog(result);
        if (com.gsl.reports.ExtentManager.hasTest()) {
            com.gsl.reports.ListOperationReporter.report(result);
        }
        return result;
    }

    private static OperationResult perform(IVoucherListColumn column, ColumnOperation operation) {
        List<String> trail = new ArrayList<>();
        String header = column.headerText();
        String what = operation.describe();
        try {
            if (!GridColumnMenu.isColumnCurrentlyVisible(column)) {
                return OperationResult.failed(OperationResult.Reason.COLUMN_HIDDEN,
                        "the column is not shown in the grid", header, what, trail);
            }
            trail.add("column [" + header + "] shown");
            if (operation instanceof ColumnOperation.Text text) {
                applyText(column, text, trail);
            } else if (operation instanceof ColumnOperation.Date date) {
                DateFlyout.apply(column, date, trail);
            } else if (operation instanceof ColumnOperation.Number number) {
                NumberFlyout.apply(column, number, trail);
            } else {
                ChoiceFlyout.apply(column, (ColumnOperation.Choice) operation, trail);
            }
            return OperationResult.ok(header, what, trail);
        } catch (OperationFailure f) {
            return OperationResult.failed(f.reason(), f.getMessage(), header, what, trail);
        } catch (ElementClickInterceptedException e) {
            return OperationResult.failed(OperationResult.Reason.CLICK_BLOCKED, firstLine(e), header, what, trail);
        } catch (LoaderStillInProgressException e) {
            return OperationResult.failed(OperationResult.Reason.MASK_BLOCKING, firstLine(e), header, what, trail);
        } catch (UnexpectedPopupException e) {
            return OperationResult.failed(OperationResult.Reason.POPUP_BLOCKING, firstLine(e), header, what, trail);
        } catch (RuntimeException e) {
            Log.warn("[ListColumnOperations] {} on [{}] failed unexpectedly: {}", what, header, e.toString());
            return OperationResult.failed(OperationResult.Reason.UNEXPECTED, e.getClass().getSimpleName() + ": " + firstLine(e),
                    header, what, trail);
        }
    }

    /**
     * An application error dialog raised by the operation (seen live: a blank "Error" box when a date filter is sent for a
     * column the server cannot compare) is dismissed and becomes the result — otherwise it would stay up and block every
     * later click, hiding the real cause.
     */
    private static OperationResult withApplicationDialog(OperationResult result) {
        // A known informational notice is OK'd and the operation carries on; only an unknown dialog is a failure.
        com.gsl.popup.PopupHandler.dismissKnownNotice();
        com.gsl.popup.PopupResult dialog = com.gsl.popup.PopupHandler.detectAndDismissNow();
        if (dialog == null) {
            return result;
        }
        String text = dialog.message() == null || dialog.message().isBlank() ? "(no message text)" : dialog.message();
        List<String> trail = new ArrayList<>(result.trail());
        trail.add("application dialog '" + dialog.header() + "': " + text + (result.success() ? "" : " (after: " + result.reason() + ")"));
        return OperationResult.failed(OperationResult.Reason.APP_ERROR_DIALOG,
                "the application showed a '" + dialog.header() + "' dialog: " + text, result.column(), result.operation(), trail);
    }

    /** What a column's Filters flyout offers (the application decides this per column). */
    public enum FlyoutKind { TEXT, NUMBER, DATE, CHOICE, UNKNOWN }

    /**
     * Opens {@code column}'s Filters flyout, reads which kind it is from the markup, and closes it again without choosing
     * anything. Lets a caller pick operations that fit the column (e.g. text on an integer column whose flyout is text).
     * The column must be shown.
     */
    public static FlyoutKind flyoutKind(IVoucherListColumn column) {
        try {
            return FlyoutKind.valueOf(FilterFlyoutDom.openFiltersFlyout(column).name());
        } finally {
            GridColumnMenu.closeAnyOpenMenu();
        }
    }

    /** Text filters reuse the proven text-flyout driver in {@link GridColumnMenu} (hover-race handling, filter settle wait). */
    private static void applyText(IVoucherListColumn column, ColumnOperation.Text op, List<String> trail) {
        FilterMatchMode mode = op.mode() == ColumnOperation.TextMode.EXACT ? FilterMatchMode.EXACT : FilterMatchMode.CONTAINS;
        boolean applied = GridColumnMenu.filterByText(column, mode, op.value());
        trail.add("text filter " + mode + " \"" + op.value() + "\" " + (applied ? "applied" : "not applied"));
        if (!applied) {
            throw new OperationFailure(OperationResult.Reason.FILTER_NOT_APPLIED,
                    "the grid did not show the result of the " + mode + " text filter \"" + op.value() + "\"");
        }
    }

    private static String firstLine(Throwable t) {
        String m = t.getMessage();
        return m == null ? t.getClass().getSimpleName() : m.split("\\R", 2)[0];
    }
}
