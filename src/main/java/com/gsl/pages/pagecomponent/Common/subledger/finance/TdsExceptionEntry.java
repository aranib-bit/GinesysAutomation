package com.gsl.pages.pagecomponent.Common.subledger.finance;

/**
 * Data model for an exception row in "Exception Details" under TDS sub-tab.
 */
public record TdsExceptionEntry(
        String dateFrom,
        String dateTo,
        String certificateNo,
        String maxLimit,
        String rate
) {
    public static TdsExceptionEntry of(String dateFrom, String dateTo, String maxLimit, String rate) {
        return new TdsExceptionEntry(dateFrom, dateTo, "", maxLimit, rate);
    }
}
