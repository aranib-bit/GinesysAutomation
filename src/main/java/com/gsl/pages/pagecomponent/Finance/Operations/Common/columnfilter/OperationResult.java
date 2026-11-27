package com.gsl.pages.pagecomponent.Finance.Operations.Common.columnfilter;

import java.util.List;

/**
 * Outcome of one {@link ListColumnOperations} call: success, or why not. Never thrown by the utility itself —
 * the caller decides (assert, report, or {@link #orThrow()}). {@link #trail()} lists the steps taken, so a report or a
 * failure classifier can show where it stopped.
 */
public record OperationResult(boolean success, Reason reason, String message, String column, String operation,
                              List<String> trail) {

    /** Why an operation did not complete. */
    public enum Reason {
        NONE,
        /** The column is not shown in the grid, so it has no header menu. */
        COLUMN_HIDDEN,
        /** The column's filter flyout is a different kind than the operation (e.g. a date operation on a text column). */
        TYPE_MISMATCH,
        /** A requested checkbox / date option does not exist in the flyout. */
        OPTION_NOT_OFFERED,
        /** The flyout did not accept the value (e.g. the calendar could not reach the month). */
        VALUE_REJECTED,
        /** The steps ran but the grid did not apply the filter. */
        FILTER_NOT_APPLIED,
        CLICK_BLOCKED,
        MASK_BLOCKING,
        POPUP_BLOCKING,
        /** The operation completed its clicks but the application answered with an error dialog (often a blank "Error" box). */
        APP_ERROR_DIALOG,
        UNEXPECTED
    }

    public static OperationResult ok(String column, String operation, List<String> trail) {
        return new OperationResult(true, Reason.NONE, "", column, operation, List.copyOf(trail));
    }

    public static OperationResult failed(Reason reason, String message, String column, String operation, List<String> trail) {
        return new OperationResult(false, reason, message, column, operation, List.copyOf(trail));
    }

    /** Throws {@link ListOperationFailedException} when the operation did not succeed. */
    public OperationResult orThrow() {
        if (!success) {
            throw new ListOperationFailedException(this);
        }
        return this;
    }

    /** Human-readable summary, used by reports and failure analysis. */
    public String describe() {
        return success
                ? "List operation OK — column [" + column + "], " + operation
                : "List operation FAILED (" + reason + ") — column [" + column + "], " + operation + ": " + message
                  + (trail.isEmpty() ? "" : "  | steps: " + String.join(" > ", trail));
    }
}
