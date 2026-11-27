package com.gsl.enums;

/**
 * The kinds of list-screen check, each with a plain-English account of what the test does and when it passes.
 * The text is shown under the test title in the Extent report so a reader needs no knowledge of the code.
 * {@code %s} placeholders are filled with the screen's display name by {@link #describe(FinListScreen)}.
 */
public enum ListCheck {

    PAGING(
            new String[]{
                    "Open the %s list with no filter and note how many rows and pages it shows.",
                    "Read page 1, jump to the last page, go back to page 1, then go to page 2.",
                    "Compare every page with the same page of the database."},
            "Each page shows exactly the rows the database has for it, page 1 looks the same before and after visiting the last page, and pages 1 and 2 share no row."),

    ORDER_BY(
            new String[]{
                    "Open the %s list with no filter.",
                    "Sort by Voucher No., Voucher Date and Owner Site, each ascending and then descending (also with up to 3 columns together).",
                    "Compare the order of the rows with the database sorted the same way."},
            "The rows appear in the same order as the database, and the sort indicators on the column headers match the sort that was applied."),

    COLUMN_FILTER(
            new String[]{
                    "Open the %s list with no filter.",
                    "For each text column, filter with 'contains' using part of a real value taken from the database.",
                    "Filter again with a value that matches nothing, then clear the filter."},
            "The grid shows exactly the rows the database returns for each filter, shows no rows when nothing matches, and Clear Filter brings back the full list."),

    COLUMN_OPERATIONS(
            new String[]{
                    "Open the %s list with no filter.",
                    "For each date, number and status column, apply the filters the column offers (for example On / After / Before a date, greater / less than a number, or a tick-box status).",
                    "Compare the rows left in the grid with the database for the same filter."},
            "The grid shows exactly the rows the database returns for every filter that was applied."),

    DOCUMENT_SEARCH(
            new String[]{
                    "Open the %s list with no filter and pick a real voucher number from the database.",
                    "Search for that number with an exact match, then with a partial match.",
                    "Search for a number that does not exist."},
            "The exact search leaves only that voucher, the partial search leaves every voucher containing the text, and a non-existent number is reported as not found without an error.");

    private final String[] steps;
    private final String passWhen;

    ListCheck(String[] steps, String passWhen) {
        this.steps = steps;
        this.passWhen = passWhen;
    }

    /** HTML text for the test description: numbered steps, the data source and the pass condition. */
    public String describe(FinListScreen screen) {
        StringBuilder sb = new StringBuilder("<b>What this test does</b><br>");
        for (int i = 0; i < steps.length; i++) {
            sb.append(i + 1).append(". ").append(String.format(steps[i], screen.displayName())).append("<br>");
        }
        sb.append("<b>Compared with:</b> ").append(screen.view()).append(" (database)<br>");
        sb.append("<b>Passes when:</b> ").append(passWhen);
        return sb.toString();
    }
}
