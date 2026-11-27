package com.gsl.pages.pagecomponent.Finance.Operations.Common;

import com.gsl.pages.enums.Finance.Operations.Common.IVoucherListColumn;
import com.gsl.utils.Log;
import com.gsl.utils.Selenium.WaitUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads list-grid data across pages: the footer's total row count, and one or more columns' cell
 * values joined row-by-row. Domain-agnostic — works on any {@link VoucherListFooterBase} and any
 * {@link IVoucherListColumn}, delegating cell reads to {@link GridColumnMenu}.
 */
public final class VoucherListGridReader {

    private static final Pattern DISPLAYING_TOTAL = Pattern.compile("of\\s+(\\d+)", Pattern.CASE_INSENSITIVE);

    private VoucherListGridReader() {
    }

    /** Total rows across all pages, parsed from "Displaying X-Y of Z"; 0 when there is no "of N" (empty grid). */
    public static int readTotal(VoucherListFooterBase footer) {
        String text = footer.getDisplayingTextIfPresent();
        Matcher m = DISPLAYING_TOTAL.matcher(text == null ? "" : text);
        if (!m.find()) {
            Log.debug("VoucherListGridReader.readTotal: no 'of N' in footer text '{}' — treating as 0", text);
            return 0;
        }
        return Integer.parseInt(m.group(1));
    }

    /** Polls until {@code readTotal} satisfies the predicate (the filter/sort commit is async). */
    public static int waitForTotal(VoucherListFooterBase footer, java.util.function.IntPredicate condition) {
        return WaitUtils.webDriverWait(WaitUtils.extJsTimeoutSeconds()).until(d -> {
            int current = readTotal(footer);
            return condition.test(current) ? current : null;
        });
    }

    /**
     * Reads {@code columns} for up to {@code maxPages} pages starting from the page currently shown;
     * returns one list per row, cells in the order of {@code columns}. Stops early on the last page.
     */
    public static List<List<String>> readRows(VoucherListFooterBase footer, List<? extends IVoucherListColumn> columns,
                                              int maxPages) {
        List<List<String>> rows = new ArrayList<>();
        for (int page = 0; page < maxPages; page++) {
            List<List<String>> perColumn = new ArrayList<>();
            int rowCount = -1;
            for (IVoucherListColumn column : columns) {
                List<String> values = GridColumnMenu.getColumnCellValuesOnCurrentPage(column);
                if (rowCount >= 0 && values.size() != rowCount) {
                    throw new IllegalStateException("Column [" + column.headerText() + "] rendered "
                            + values.size() + " cells but an earlier column rendered " + rowCount
                            + " — grid changed while reading (page " + footer.getCurrentPageNo() + ").");
                }
                rowCount = values.size();
                perColumn.add(values);
            }
            for (int r = 0; r < Math.max(rowCount, 0); r++) {
                List<String> row = new ArrayList<>(columns.size());
                for (List<String> col : perColumn) row.add(col.get(r));
                rows.add(row);
            }
            if (page == maxPages - 1 || !footer.isNextPageEnabled()) break;
            int expectedPage = footer.getCurrentPageNo() + 1;
            footer.clickNextPage();
            WaitUtils.webDriverWait(WaitUtils.extJsTimeoutSeconds())
                    .until(d -> footer.getCurrentPageNo() == expectedPage);
        }
        return rows;
    }

    /** Jumps to the last page and waits until the footer shows it; returns that page number. */
    public static int goToLastPage(VoucherListFooterBase footer) {
        int last = footer.getTotalPageNo();
        if (footer.getCurrentPageNo() != last) {
            footer.clickLastPage();
            WaitUtils.webDriverWait(WaitUtils.extJsTimeoutSeconds()).until(d -> footer.getCurrentPageNo() == last);
        }
        return last;
    }

    /** Jumps to page 1 and waits until the footer shows it. */
    public static void goToFirstPage(VoucherListFooterBase footer) {
        if (footer.getCurrentPageNo() != 1) {
            footer.clickFirstPage();
            WaitUtils.webDriverWait(WaitUtils.extJsTimeoutSeconds()).until(d -> footer.getCurrentPageNo() == 1);
        }
    }

    /** Moves to the next page and waits until the footer shows it; returns that page number. */
    public static int goToNextPage(VoucherListFooterBase footer) {
        int next = footer.getCurrentPageNo() + 1;
        footer.clickNextPage();
        WaitUtils.webDriverWait(WaitUtils.extJsTimeoutSeconds()).until(d -> footer.getCurrentPageNo() == next);
        return next;
    }

    /** Single-column convenience over {@link #readRows}. */
    public static List<String> readColumn(VoucherListFooterBase footer, IVoucherListColumn column, int maxPages) {
        List<String> values = new ArrayList<>();
        for (List<String> row : readRows(footer, List.of(column), maxPages)) values.add(row.get(0));
        return values;
    }
}
