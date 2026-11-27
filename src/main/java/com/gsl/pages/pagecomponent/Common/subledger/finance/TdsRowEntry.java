package com.gsl.pages.pagecomponent.Common.subledger.finance;

import java.util.List;

/**
 * Data model for a row in "TDS Information" under TDS sub-tab
 * with its associated exception details.
 */
public record TdsRowEntry(
        String organizationUnit,
        String tdsName,
        String section,
        List<TdsExceptionEntry> exceptions
) {
    public static TdsRowEntry of(String tdsName) {
        return new TdsRowEntry(null, tdsName, null, List.of());
    }

    public static TdsRowEntry of(String tdsName, List<TdsExceptionEntry> exceptions) {
        return new TdsRowEntry(null, tdsName, null, exceptions);
    }

    public static TdsRowEntry of(String organizationUnit, String tdsName, List<TdsExceptionEntry> exceptions) {
        return new TdsRowEntry(organizationUnit, tdsName, null, exceptions);
    }
}
