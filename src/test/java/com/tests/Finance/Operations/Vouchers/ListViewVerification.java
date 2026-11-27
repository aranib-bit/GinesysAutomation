package com.tests.Finance.Operations.Vouchers;

import com.gsl.annotations.FrameworkAnnotation;
import com.gsl.config.ConfigFactory;
import com.gsl.database.DbAvailability;
import com.gsl.database.query.FinVoucherListQuery;
import com.gsl.driver.DriverManager;
import com.gsl.driver.SessionManager;
import com.gsl.enums.FinListScreen;
import com.gsl.enums.ListCheck;
import com.gsl.enums.TestAuthor;
import com.gsl.reports.ExtentReport;
import com.gsl.pages.Finance.Operations.ApVoucherListPage;
import com.gsl.pages.Finance.Operations.ArVoucherListPage;
import com.gsl.pages.Finance.Operations.GeneralVoucherListPage;
import com.gsl.pages.HomePage;
import com.gsl.pages.enums.Finance.MainMenuType;
import com.gsl.pages.enums.Finance.Operations.Common.ColumnDataType;
import com.gsl.pages.enums.Finance.Operations.Common.CommonVoucherListColumn;
import com.gsl.pages.enums.Finance.Operations.Common.IVoucherListColumn;
import com.gsl.pages.enums.Finance.Operations.OperationsMenuType;
import com.gsl.pages.enums.topmenucomponent.MainModuleType;
import com.gsl.pages.pagecomponent.Finance.Operations.Common.GridColumnMenu;
import com.gsl.pages.pagecomponent.Finance.Operations.Common.GridColumnMenu.SortSpec;
import com.gsl.pages.pagecomponent.Finance.Operations.Common.VoucherListGridReader;
import com.gsl.pages.pagecomponent.Finance.Operations.Common.VoucherListPageBase;
import com.gsl.pages.pagecomponent.Finance.Operations.Common.columnfilter.ListColumnOperations;
import com.gsl.pages.pagecomponent.Finance.Operations.Common.columnfilter.OperationResult;
import com.gsl.utils.dataprovider.fixture.finance.DocumentSearchStrategy;
import com.gsl.utils.list.ColumnOperation;
import com.gsl.utils.list.KnownFindings;
import com.gsl.utils.list.FilterChoice;
import com.gsl.reports.ExtentLogger;
import com.gsl.reports.ListValidationReporter;
import com.gsl.reports.ReportLogger;
import com.gsl.reports.StepSummaryBuffer;
import com.gsl.reports.StepExecutor;
import com.gsl.testdata.UserCredential;
import com.gsl.utils.NavigationUtils;
import com.gsl.utils.list.ListAssertions;
import com.gsl.utils.list.ListOperator;
import com.gsl.utils.list.ListQuerySpec;
import com.tests.WebTest;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * List-page VALIDATION for the Finance voucher lists (General / AP / AR). Every scenario applies a
 * column filter or an order-by in the UI, computes the EXPECTED result independently from the
 * database — the module's {@code NRV_VOUCHER_*_LIST} view INNER JOINed to {@code HRDEMP_OU} for the
 * connected OU and user, plus the same filter/sort/paging (Finance list-view QA reference §3, §11) —
 * and compares the grid to it exactly: total row count, and cell by cell for the rows on the first
 * {@code listverify.maxPages} pages (default 3). Each comparison is rendered in the Extent report as
 * an expected-vs-actual table ({@link ListValidationReporter}).
 *
 * <p>Needs {@code db.available=yes} (skips otherwise). Grid column to list-DTO property mapping is
 * data: {@link com.gsl.enums.ListViewColumn}. Only STRING columns have a column-filter
 * mechanism today; DATE/NUMBER/ENUM filters and the advanced filter are follow-ups.
 * Run headless: {@code mvn test -Plist-verify -Denv=staging -Drunmode=local -Dheadless=true}.
 */
public class ListViewVerification extends WebTest {

    private static final int MAX_PAGES = Integer.getInteger("listverify.maxPages", 3);
    /** How long to wait for the UI to save grid state — observed 70-110 ms; 10 s leaves a wide margin without hiding a missing save. */
    private static final long GRID_STATE_SAVE_WAIT_MS = Long.getLong("listverify.stateSaveWaitMs", 10_000L);
    private static final Pattern DISPLAYING_RANGE = Pattern.compile("(\\d+)\\s*-\\s*(\\d+)");
    private static final String NO_MATCH = "ZZ~NOMATCH~ZZ";

    /** Optional {@code -Dlistverify.columns="Cheque Label,Released By"} — re-run only those column-filter steps. */
    private static final java.util.Set<String> COLUMN_ONLY = java.util.Arrays.stream(
                    System.getProperty("listverify.columns", "").split(","))
            .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toSet());

    
    /** DB scope the UI list runs in: which view, which employee, which connected OU. */
    private record Scope(FinListScreen screen, long hrdempCode, long ouCode) {
        String view() { return screen.view(); }
        String domainKey() { return screen.columnMapKey(); }
    }

    // ── Column filter ────────────────────────────────────────────────────────────────

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceGenVoucher")
    @Test(description = "General Voucher list - text column filters return exactly the matching rows")
    public void generalVoucherColumnFilter() {
        runColumnFilter(OperationsMenuType.CATEGORY, GeneralVoucherListPage.class, FinListScreen.GV);
    }

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceAPVoucher")
    @Test(description = "AP Voucher list - text column filters return exactly the matching rows")
    public void apVoucherColumnFilter() {
        runColumnFilter(OperationsMenuType.APVOUCHER, ApVoucherListPage.class, FinListScreen.AP);
    }

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceARVoucher")
    @Test(description = "AR Voucher list - text column filters return exactly the matching rows")
    public void arVoucherColumnFilter() {
        runColumnFilter(OperationsMenuType.ARVOUCHER, ArVoucherListPage.class, FinListScreen.AR);
    }

    // ── Order by ─────────────────────────────────────────────────────────────────────

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceGenVoucher")
    @Test(description = "General Voucher list - sorting by up to 3 columns shows rows in the database order")
    public void generalVoucherOrderBy() {
        runOrderBy(OperationsMenuType.CATEGORY, GeneralVoucherListPage.class, FinListScreen.GV);
    }

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceAPVoucher")
    @Test(description = "AP Voucher list - sorting by up to 3 columns shows rows in the database order")
    public void apVoucherOrderBy() {
        runOrderBy(OperationsMenuType.APVOUCHER, ApVoucherListPage.class, FinListScreen.AP);
    }

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceARVoucher")
    @Test(description = "AR Voucher list - sorting by up to 3 columns shows rows in the database order")
    public void arVoucherOrderBy() {
        runOrderBy(OperationsMenuType.ARVOUCHER, ArVoucherListPage.class, FinListScreen.AR);
    }

    // ── Column operations: date / checkbox-list / number / text-on-status columns ───────

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceGenVoucher")
    @Test(description = "General Voucher list - date, number and status filters return exactly the matching rows")
    public void generalVoucherColumnOperations() {
        runColumnOperations(OperationsMenuType.CATEGORY, GeneralVoucherListPage.class, FinListScreen.GV);
    }

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceAPVoucher")
    @Test(description = "AP Voucher list - date, number and status filters return exactly the matching rows")
    public void apVoucherColumnOperations() {
        runColumnOperations(OperationsMenuType.APVOUCHER, ApVoucherListPage.class, FinListScreen.AP);
    }

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceARVoucher")
    @Test(description = "AR Voucher list - date, number and status filters return exactly the matching rows")
    public void arVoucherColumnOperations() {
        runColumnOperations(OperationsMenuType.ARVOUCHER, ArVoucherListPage.class, FinListScreen.AR);
    }

    /**
     * Every non-text filter shape the grid offers, driven through {@link ListColumnOperations} and compared with the
     * view: checkbox-list columns (each choice alone, plus a pair), date columns (On / After / Before a real date),
     * number columns (greater / less / equals a real value) and status/boolean columns whose flyout is plain text.
     * Columns are discovered from {@code allColumns()}; operations are derived from each column's data type and
     * {@code choices()}, so a new list screen needs only its column enum and property map.
     */
    private static <P extends VoucherListPageBase<?, ?, ?, ?, ?>> void runColumnOperations(
            OperationsMenuType menu, Class<P> pageClass, FinListScreen screen) {
        final String view = screen.view();
        ExtentReport.setTestDescription(ListCheck.COLUMN_OPERATIONS.describe(screen));
        P list = openCleanList(menu, pageClass);
        Scope scope = resolveScope(list, screen);
        long baseline = VoucherListGridReader.readTotal(list.getGridFooter());
        List<Throwable> failures = new ArrayList<>();

        for (IVoucherListColumn column : list.getMainGrid().allColumns()) {
            if (!COLUMN_ONLY.isEmpty() && !COLUMN_ONLY.contains(column.headerText())) continue;
            String property = propertyOf(scope, column);
            if (property == null) continue;
            ListColumnOperations.FlyoutKind kind = column.choices() != null ? ListColumnOperations.FlyoutKind.CHOICE
                    : column.dataType() == ColumnDataType.STRING ? ListColumnOperations.FlyoutKind.TEXT
                    : flyoutKindOf(list, column);
            for (ColumnOperation operation : operationsFor(scope, column, property, kind)) {
                String label = "Column operation [" + column.headerText() + "] " + operation.describe();
                Throwable t = StepExecutor.stepSoft(label + " — validated against " + view, () -> {
                    boolean wasVisible = list.isColumnVisible(column);
                    try {
                        if (!wasVisible) list.showColumn(column);
                        list.clearFilterAndRefreshList().resetToFirstPageIfEnabled();
                        VoucherListGridReader.waitForTotal(list.getGridFooter(), n -> n == baseline);

                        OperationResult result = ListColumnOperations.apply(column, operation);
                        Assert.assertTrue(result.success(), result.describe());

                        ListQuerySpec expected = ListQuerySpec.create().where(property, operation);
                        awaitGridSettled(list, scope, expected);
                        validate(label, "Column operation: " + column.headerText() + " " + operation.describe(),
                                list, scope, gridSorted(list, scope).where(property, operation),
                                List.of(CommonVoucherListColumn.VOUCHER_NO, column));
                        ExtentLogger.passWithScreenshot(label);
                    } finally {
                        if (!wasVisible && list.isColumnVisible(column)) list.hideColumn(column);
                    }
                });
                if (t != null) failures.add(t);
            }
        }
        assertNoNewFailures(failures, "column operation");
    }

    /** The operations worth checking on a column, from its data type and choice enum, using real values from the view. */
    private static List<ColumnOperation> operationsFor(Scope scope, IVoucherListColumn column, String property,
                                                          ListColumnOperations.FlyoutKind kind) {
        List<ColumnOperation> ops = new ArrayList<>();
        if (column.choices() != null) {
            FilterChoice[] all = column.choices().getEnumConstants();
            for (FilterChoice c : all) ops.add(ColumnOperation.choice(c));
            if (all.length >= 2) ops.add(ColumnOperation.choice(all[0], all[1]));
            return ops;
        }
        List<String> samples = FinVoucherListQuery.sampleValues(scope.view(), scope.hrdempCode(), scope.ouCode(), property, 1);
        if (samples.isEmpty()) {
            ReportLogger.info("[" + column.headerText() + "] has no value in the user scope — no column operation exercised.");
            return ops;
        }
        String sample = samples.get(0);
        // The application decides the filter flyout per column, so the operations follow the live flyout kind, not the data type.
        switch (kind) {
            case DATE -> {
                // The most recent date with rows keeps the calendar walk short (one month click per month away from today).
                String latest = FinVoucherListQuery.maxValue(scope.view(), scope.hrdempCode(), scope.ouCode(), property);
                LocalDate d = LocalDate.parse((latest == null ? sample : latest).substring(0, 10));
                ops.add(ColumnOperation.date(ColumnOperation.DateOp.ON, d));
                ops.add(ColumnOperation.date(ColumnOperation.DateOp.AFTER, d));
                ops.add(ColumnOperation.date(ColumnOperation.DateOp.BEFORE, d));
            }
            case NUMBER -> {
                BigDecimal v = new BigDecimal(sample);
                ops.add(ColumnOperation.number(ColumnOperation.NumberOp.EQUALS, v));
                ops.add(ColumnOperation.number(ColumnOperation.NumberOp.GREATER_THAN, v));
                ops.add(ColumnOperation.number(ColumnOperation.NumberOp.LESS_THAN, v));
            }
            case TEXT -> {
                if (column.dataType() != ColumnDataType.STRING) { // STRING columns are covered by the contains-filter tests
                    ops.add(ColumnOperation.exact(sample));
                }
            }
            default -> ReportLogger.info("[" + column.headerText() + "] has a " + kind + " filter flyout and no choice enum — not exercised.");
        }
        return ops;
    }

    /** One Extent table per operation: what was asked, what happened, and the steps taken. */
    private static void reportOperation(OperationResult r) {
        ReportLogger.infoLabeledTable("Column operation — " + r.operation() + " on [" + r.column() + "]", new String[][]{
                {"Field", "Value"},
                {"Column", r.column()},
                {"Operation", r.operation()},
                {"Result", r.success() ? "SUCCESS" : "FAILED (" + r.reason() + ")"},
                {"Message", r.success() ? "" : r.message()},
                {"Steps", String.join("  >  ", r.trail())}});
    }

    // ── Document no. search (the cascade Edit / Delete / Revert rely on) ─────────────────

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceGenVoucher")
    @Test(description = "General Voucher list - searching a document number finds that voucher")
    public void generalVoucherDocumentSearch() {
        runDocumentSearch(OperationsMenuType.CATEGORY, GeneralVoucherListPage.class, FinListScreen.GV);
    }

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceAPVoucher")
    @Test(description = "AP Voucher list - searching a document number finds that voucher")
    public void apVoucherDocumentSearch() {
        runDocumentSearch(OperationsMenuType.APVOUCHER, ApVoucherListPage.class, FinListScreen.AP);
    }

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceARVoucher")
    @Test(description = "AR Voucher list - searching a document number finds that voucher")
    public void arVoucherDocumentSearch() {
        runDocumentSearch(OperationsMenuType.ARVOUCHER, ArVoucherListPage.class, FinListScreen.AR);
    }

    /**
     * Runs each filter tier of {@link DocumentSearchStrategy} on a real voucher number taken from the view: exact
     * match must leave exactly that voucher, partial match must leave every voucher containing the text, and a number
     * that does not exist must be reported as not found (false), not as an error. Page-by-page is covered by
     * {@code selectDocumentFast} in the Edit/Delete/Revert tests.
     */
    private static <P extends VoucherListPageBase<?, ?, ?, ?, ?>> void runDocumentSearch(
            OperationsMenuType menu, Class<P> pageClass, FinListScreen screen) {
        ExtentReport.setTestDescription(ListCheck.DOCUMENT_SEARCH.describe(screen));
        P list = openCleanList(menu, pageClass);
        Scope scope = resolveScope(list, screen);
        long baseline = VoucherListGridReader.readTotal(list.getGridFooter());
        String docNo = FinVoucherListQuery.sampleValues(scope.view(), scope.hrdempCode(), scope.ouCode(), "VoucherNumber", 1).get(0);
        String property = "VoucherNumber";
        List<Throwable> failures = new ArrayList<>();

        record Tier(DocumentSearchStrategy strategy, ColumnOperation operation, String search) { }
        List<Tier> tiers = List.of(
                new Tier(DocumentSearchStrategy.EXACT_MATCH, ColumnOperation.exact(docNo), docNo),
                new Tier(DocumentSearchStrategy.PARTIAL_MATCH, ColumnOperation.contains(docNo), docNo));
        for (Tier tier : tiers) {
            Throwable t = StepExecutor.stepSoft("Document no. search via " + tier.strategy() + " [" + docNo + "]", () -> {
                list.clearFilterAndRefreshList().resetToFirstPageIfEnabled();
                VoucherListGridReader.waitForTotal(list.getGridFooter(), n -> n == baseline);
                Assert.assertTrue(tier.strategy().attempt(list, tier.search()),
                        tier.strategy() + " did not find and select " + docNo);
                awaitGridSettled(list, scope, ListQuerySpec.create().where(property, tier.operation()));
                validate("Document no. search via " + tier.strategy(), "Document search tier " + tier.strategy() + " on " + docNo,
                        list, scope, gridSorted(list, scope).where(property, tier.operation()),
                        List.of(CommonVoucherListColumn.VOUCHER_NO));
                ExtentLogger.passWithScreenshot("Document search " + tier.strategy());
            });
            if (t != null) failures.add(t);
        }

        Throwable missing = StepExecutor.stepSoft("Document no. search for a number that does not exist is reported as not found", () -> {
            list.clearFilterAndRefreshList().resetToFirstPageIfEnabled();
            VoucherListGridReader.waitForTotal(list.getGridFooter(), n -> n == baseline);
            Assert.assertFalse(DocumentSearchStrategy.EXACT_MATCH.attempt(list, "ZZ/NOT/EXISTING/99-99"),
                    "a voucher number that does not exist must not be reported as found");
            ReportLogger.pass("Exact-match search for a non-existent number returned false (not found), without an error.");
        });
        if (missing != null) failures.add(missing);
        assertNoNewFailures(failures, "document search");
    }

    // ── Known findings and flyout kind helpers ──────────────────────────────────────────

    private static final KnownFindings KNOWN_FINDINGS = loadKnownFindings();
    private static final boolean STRICT = Boolean.getBoolean("listverify.strict");

    /**
     * Ends a scenario: failures that match a catalogued application finding ({@code ListViewKnownFindings.properties})
     * are reported as KNOWN FINDINGS and do not fail the test; any other failure still does. With
     * {@code -Dlistverify.strict=true} known findings fail the test too.
     */
    private static void assertNoNewFailures(List<Throwable> failures, String what) {
        List<Throwable> unknown = new ArrayList<>();
        List<String[]> known = new ArrayList<>();
        known.add(new String[]{"Known finding", "Occurrences", "Note"});
        java.util.Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        java.util.Map<String, String> notes = new java.util.HashMap<>();
        for (Throwable t : failures) {
            String message = String.valueOf(t.getMessage());
            var finding = KNOWN_FINDINGS.classify(message);
            if (finding.isPresent() && !STRICT) {
                counts.merge(finding.get().id(), 1, Integer::sum);
                notes.put(finding.get().id(), finding.get().note());
            } else {
                unknown.add(t);
            }
        }
        if (!counts.isEmpty()) {
            counts.forEach((id, n) -> known.add(new String[]{id, String.valueOf(n), notes.get(id)}));
            ReportLogger.infoLabeledTable("KNOWN FINDINGS (" + what + ") — shown red as steps, not failing the test", known.toArray(new String[0][]));
            ExtentLogger.warning("KNOWN FINDINGS in " + what + ": " + counts);
        }
        Assert.assertTrue(unknown.isEmpty(), unknown.size() + " " + what + " step(s) failed: " + unknown);
    }

    /** The filter flyout kind of a column, read from the live flyout (the column is shown for the check and hidden again). */
    private static ListColumnOperations.FlyoutKind flyoutKindOf(VoucherListPageBase<?, ?, ?, ?, ?> list, IVoucherListColumn column) {
        boolean wasVisible = list.isColumnVisible(column);
        try {
            if (!wasVisible) list.showColumn(column);
            return ListColumnOperations.flyoutKind(column);
        } finally {
            if (!wasVisible && list.isColumnVisible(column)) list.hideColumn(column);
        }
    }

    private static KnownFindings loadKnownFindings() {
        Properties p = new Properties();
        try (InputStream in = ListViewVerification.class.getClassLoader().getResourceAsStream("Finance/ListViewKnownFindings.properties")) {
            if (in != null) p.load(in);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot read Finance/ListViewKnownFindings.properties", e);
        }
        return KnownFindings.of(p);
    }

    // ── Paging consistency ───────────────────────────────────────────────────────────

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceGenVoucher")
    @Test(description = "General Voucher list - paging shows the same rows as the database")
    public void generalVoucherPaging() {
        runPaging(OperationsMenuType.CATEGORY, GeneralVoucherListPage.class, FinListScreen.GV);
    }

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceAPVoucher")
    @Test(description = "AP Voucher list - paging shows the same rows as the database")
    public void apVoucherPaging() {
        runPaging(OperationsMenuType.APVOUCHER, ApVoucherListPage.class, FinListScreen.AP);
    }

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceARVoucher")
    @Test(description = "AR Voucher list - paging shows the same rows as the database")
    public void arVoucherPaging() {
        runPaging(OperationsMenuType.ARVOUCHER, ArVoucherListPage.class, FinListScreen.AR);
    }

    /**
     * Reads page 1, jumps to the last page, returns to page 1 and then goes to page 2 — each page is checked
     * against the same page of the expected data (Skip/Take, MD §3.4), page 1 is compared with its own first
     * visit to expose any disparity after navigating away and back, and pages 1 and 2 must not share a row.
     */
    private static <P extends VoucherListPageBase<?, ?, ?, ?, ?>> void runPaging(
            OperationsMenuType menu, Class<P> pageClass, FinListScreen screen) {
        final String view = screen.view();
        final String domainKey = screen.columnMapKey();
        ExtentReport.setTestDescription(ListCheck.PAGING.describe(screen));
        P list = openCleanList(menu, pageClass);
        Scope scope = resolveScope(list, screen);
        List<IVoucherListColumn> cols = List.of(CommonVoucherListColumn.VOUCHER_NO, CommonVoucherListColumn.VOUCHER_DATE);
        ListQuerySpec spec = gridSorted(list, scope);
        var footer = list.getGridFooter();
        long total = VoucherListGridReader.readTotal(footer);
        int pageSize = firstPageSize(list);
        int totalPages = footer.getTotalPageNo();
        if (totalPages < 2) throw new SkipException("Only " + totalPages + " page(s) in this list — nothing to page through.");
        int expectedPages = (int) Math.ceil(total / (double) pageSize);
        ReportLogger.infoLabeledTable("Paging facts", new String[][]{{"Check", "Value"},
                {"Total rows", String.valueOf(total)}, {"Page size (page 1 rows)", String.valueOf(pageSize)},
                {"Pages — footer", String.valueOf(totalPages)}, {"Pages — ceil(total/pageSize)", String.valueOf(expectedPages)}});
        List<Throwable> failures = new ArrayList<>();
        final List<List<String>>[] page1First = new List[1];
        final List<List<String>>[] page1Again = new List[1];
        final List<List<String>>[] page2 = new List[1];

        record Step(String name, Runnable body) { }
        List<Step> steps = List.of(
            new Step("Footer page count equals ceil(total / page size)", () -> Assert.assertEquals(totalPages, expectedPages,
                    "footer says " + totalPages + " page(s) for " + total + " rows at " + pageSize + " per page")),
            new Step("Page 1 — first visit, validated against " + view, () ->
                    page1First[0] = validatePage("Page 1 (first visit)", "Page 1 of " + totalPages, list, scope, spec, cols, 1, pageSize)),
            new Step("Last page (" + totalPages + ") — validated against " + view, () -> {
                int last = VoucherListGridReader.goToLastPage(footer);
                int lastSize = (int) (total - (long) (last - 1) * pageSize);
                validatePage("Last page", "Page " + last + " of " + totalPages, list, scope, spec, cols, last, pageSize);
                ReportLogger.business("Last page should hold " + lastSize + " row(s).");
            }),
            new Step("Back to page 1 — contents equal the first visit and the data source", () -> {
                VoucherListGridReader.goToFirstPage(footer);
                page1Again[0] = validatePage("Page 1 (after visiting the last page)", "Page 1 of " + totalPages, list, scope, spec, cols, 1, pageSize);
                compareVisits("Page 1: first visit vs after the last page", page1First[0], page1Again[0], cols);
            }),
            new Step("Page 2 — validated against " + view + " and disjoint from page 1", () -> {
                VoucherListGridReader.goToNextPage(footer);
                page2[0] = validatePage("Page 2", "Page 2 of " + totalPages, list, scope, spec, cols, 2, pageSize);
                java.util.Set<String> p1 = page1Again[0].stream().map(r -> r.get(0)).collect(Collectors.toSet());
                List<String> overlap = page2[0].stream().map(r -> r.get(0)).filter(p1::contains).toList();
                Assert.assertTrue(overlap.isEmpty(), "Voucher(s) shown on both page 1 and page 2: " + overlap);
                ReportLogger.pass("Pages 1 and 2 share no voucher.");
                ExtentLogger.passWithScreenshot("Paging page 2");
            }));
        for (Step s : steps) {
            Throwable t = StepExecutor.stepSoft(s.name(), s.body()::run);
            if (t != null) failures.add(t);
        }
        assertNoNewFailures(failures, "paging");
    }

    /** Reports and asserts that two reads of the same page (separate visits) are identical, cell by cell. */
    private static void compareVisits(String title, List<List<String>> before, List<List<String>> after,
                                      List<IVoucherListColumn> columns) {
        List<String> headers = columns.stream().map(IVoucherListColumn::headerText).toList();
        List<List<Boolean>> matches = new ArrayList<>();
        for (int r = 0; r < Math.max(before.size(), after.size()); r++) {
            List<Boolean> row = new ArrayList<>();
            for (int c = 0; c < columns.size(); c++) {
                row.add(r < before.size() && r < after.size()
                        && ListAssertions.valuesEqual(kindOf(columns.get(c)), before.get(r).get(c), after.get(r).get(c)));
            }
            matches.add(row);
        }
        List<String> mismatches = ListValidationReporter.report(new ListValidationReporter.Validation(
                title, "Same page read on two visits", "The grid itself — first visit (expected) vs later visit (grid)", null,
                before.size(), after.size(), headers, before, after, matches));
        Assert.assertTrue(mismatches.isEmpty(), title + ": " + mismatches.size() + " disparity(ies); first: "
                + (mismatches.isEmpty() ? "" : mismatches.get(0)));
    }

    // ── Setup: login, open list, resolve the DB scope the UI is showing ─────────────────

    private static <P extends VoucherListPageBase<?, ?, ?, ?, ?>> P openCleanList(
            OperationsMenuType menu, Class<P> pageClass) {
        if (!DbAvailability.isAvailable()) {
            throw new SkipException("List validation needs the database for expected data (db.available=no on this env).");
        }
        final HomePage[] home = new HomePage[1];
        final Object[] page = new Object[1];
        StepExecutor.step("Login to Application", () -> {
            UserCredential u = DriverManager.getCurrentUser();
            home[0] = SessionManager.ensureLoggedIn(u);
            ReportLogger.business("Logged in as: " + u.username());
        });
        StepExecutor.step("Open " + menu.getName() + " list (Finance > Operations > " + menu.getGroup() + ")", () ->
                page[0] = NavigationUtils.navigateToFinanceSideMenu(home[0], MainMenuType.OPERATIONS, menu, pageClass));
        P list = pageClass.cast(page[0]);
        StepExecutor.step("Reset the list to unfiltered, first page", () -> {
            list.clearFilterAndRefreshList().resetToFirstPageIfEnabled();
            ReportLogger.business("Baseline row total shown by the grid: " + VoucherListGridReader.readTotal(list.getGridFooter()));
        });
        return list;
    }

    /** Finds the connected OU: the one whose scoped view row count equals what the grid shows unfiltered. */
    private static Scope resolveScope(VoucherListPageBase<?, ?, ?, ?, ?> list, FinListScreen screen) {
        final String view = screen.view();
        final Scope[] scope = new Scope[1];
        StepExecutor.step("Work out which database rows this user can see (user and connected OU)", () -> {
            String login = DriverManager.getCurrentUser().username();
            Long user = FinVoucherListQuery.hrdempCodeOf(login);
            Assert.assertNotNull(user, "No hrdemp row for login '" + login + "' — cannot compute the user's list scope.");
            long uiTotal = VoucherListGridReader.readTotal(list.getGridFooter());
            List<Long> ous = FinVoucherListQuery.allocatedOus(user);
            List<String[]> rows = new ArrayList<>();
            rows.add(new String[]{"Connected OU candidate (hrdemp_ou)", "Rows in " + view + " for this user"});
            Long match = null;
            for (Long ou : ous) {
                long n = FinVoucherListQuery.count(view, user, ou);
                rows.add(new String[]{String.valueOf(ou), String.valueOf(n)});
                if (n == uiTotal && match == null) match = ou;
            }
            rows.add(new String[]{"Grid total (no filter)", String.valueOf(uiTotal)});
            ReportLogger.infoLabeledTable("Scope calibration — user " + login + " (hrdemp " + user + ")", rows.toArray(new String[0][]));
            Assert.assertNotNull(match, "No OU scope of user '" + login + "' reproduces the grid's unfiltered total " + uiTotal
                    + " from " + view + " (see the Scope calibration table) — either the UI applies a default saved criteria"
                    + " that the expected query does not, or the connected OU is not one of the user's allocations.");
            scope[0] = new Scope(screen, user, match);
            ReportLogger.business("Expected-data scope: view=" + view + ", hrdemp=" + user + ", connected OU=" + match);
        });
        return scope[0];
    }

    // ── Column filter ────────────────────────────────────────────────────────────────

    private static <P extends VoucherListPageBase<?, ?, ?, ?, ?>> void runColumnFilter(
            OperationsMenuType menu, Class<P> pageClass, FinListScreen screen) {
        final String view = screen.view();
        final String domainKey = screen.columnMapKey();
        ExtentReport.setTestDescription(ListCheck.COLUMN_FILTER.describe(screen));
        P list = openCleanList(menu, pageClass);
        Scope scope = resolveScope(list, screen);
        long baseline = VoucherListGridReader.readTotal(list.getGridFooter());
        List<Throwable> failures = new ArrayList<>();

        for (IVoucherListColumn column : list.getMainGrid().allColumns()) {
            if (column.dataType() != ColumnDataType.STRING) continue;
            if (!COLUMN_ONLY.isEmpty() && !COLUMN_ONLY.contains(column.headerText())) continue;
            String property = propertyOf(scope, column);
            if (property == null) {
                ReportLogger.info("No property mapping for " + domainKey + "." + enumName(column) + " — not validated.");
                continue;
            }
            Throwable t = StepExecutor.stepSoft("Filter [" + column.headerText() + "] contains — validated against " + view, () -> {
                boolean wasVisible = list.isColumnVisible(column);
                try {
                    if (!wasVisible) list.showColumn(column);
                    list.clearFilterAndRefreshList().resetToFirstPageIfEnabled();
                    VoucherListGridReader.waitForTotal(list.getGridFooter(), n -> n == baseline);

                    List<String> samples = FinVoucherListQuery.sampleValues(view, scope.hrdempCode(), scope.ouCode(), property, 1);
                    if (samples.isEmpty()) {
                        ReportLogger.info("[" + column.headerText() + "] has no non-blank value in the user's scope — filter not exercised.");
                        return;
                    }
                    String needle = partOf(samples.get(0));
                    ReportLogger.business("Filter value (a part of a real value taken from the database): \"" + needle + "\"");
                    Assert.assertTrue(ListColumnOperations.apply(column, ColumnOperation.contains(needle)).success(),
                            "contains filter on [" + column.headerText() + "] was not applied");
                    awaitGridSettled(list, scope, ListQuerySpec.create().where(property, ListOperator.CONTAINS, needle));
                    validate("Filter [" + column.headerText() + "] contains \"" + needle + "\"",
                            "Column filter: " + column.headerText() + " contains \"" + needle + "\"",
                            list, scope, gridSorted(list, scope).where(property, ListOperator.CONTAINS, needle),
                            List.of(CommonVoucherListColumn.VOUCHER_NO, column));

                    Assert.assertTrue(ListColumnOperations.apply(column, ColumnOperation.contains(NO_MATCH)).success(),
                            "no-match contains filter on [" + column.headerText() + "] was not applied");
                    awaitGridSettled(list, scope, ListQuerySpec.create().where(property, ListOperator.CONTAINS, NO_MATCH));
                    validate("Filter [" + column.headerText() + "] with a value that matches nothing",
                            "Column filter: " + column.headerText() + " contains \"" + NO_MATCH + "\"",
                            list, scope, gridSorted(list, scope).where(property, ListOperator.CONTAINS, NO_MATCH),
                            List.of(CommonVoucherListColumn.VOUCHER_NO));

                    list.clearFilterAndRefreshList();
                    VoucherListGridReader.waitForTotal(list.getGridFooter(), n -> n == baseline);
                    ReportLogger.pass("Clear Filter restored the unfiltered total (" + baseline + ").");
                    ExtentLogger.passWithScreenshot("Filter " + column.headerText());
                } finally {
                    if (!wasVisible && list.isColumnVisible(column)) list.hideColumn(column);
                }
            });
            if (t != null) failures.add(t);
        }
        assertNoNewFailures(failures, "column filter");
    }

    // ── Order by ─────────────────────────────────────────────────────────────────────

    private static <P extends VoucherListPageBase<?, ?, ?, ?, ?>> void runOrderBy(
            OperationsMenuType menu, Class<P> pageClass, FinListScreen screen) {
        final String view = screen.view();
        final String domainKey = screen.columnMapKey();
        ExtentReport.setTestDescription(ListCheck.ORDER_BY.describe(screen));
        P list = openCleanList(menu, pageClass);
        Scope scope = resolveScope(list, screen);
        IVoucherListColumn no = CommonVoucherListColumn.VOUCHER_NO;
        IVoucherListColumn date = CommonVoucherListColumn.VOUCHER_DATE;
        IVoucherListColumn site = CommonVoucherListColumn.OWNER_SITE;
        Throwable atLoad = StepExecutor.stepSoft("Grid state at load — grid (1)/(2)/(3) and ASC/DESC vs gridstate", () ->
                verifyGridState("list as loaded", list, scope));
        List<Throwable> failures = new ArrayList<>();
        if (atLoad != null) failures.add(atLoad);

        for (IVoucherListColumn column : List.of(no, date, site)) {
            for (boolean asc : new boolean[]{true, false}) {
                String label = "Order by [" + column.headerText() + "] " + (asc ? "ascending" : "descending");
                Throwable t = StepExecutor.stepSoft(label + " — validated against " + view, () -> {
                    boolean wasVisible = list.isColumnVisible(column);
                    try {
                        if (!wasVisible) list.showColumn(column);
                        if (asc) list.sortColumnAscending(column); else list.sortColumnDescending(column);
                        list.resetToFirstPageIfEnabled();
                        assertLeadingSort(List.of(new SortSpec(column, asc)));
                        ListQuerySpec spec = gridSorted(list, scope);
                        validate(label, "Order by " + column.headerText() + (asc ? " ASC" : " DESC"),
                                list, scope, spec, List.of(column));
                        String dir = GridColumnMenu.getSortDirection(column).orElse("none");
                        Assert.assertEquals(dir, asc ? "ascending" : "descending", "aria-sort on the header");
                        verifyGridState(label + " — after the sort", list, scope);
                        ExtentLogger.passWithScreenshot(label);
                    } finally {
                        if (!wasVisible && list.isColumnVisible(column)) list.hideColumn(column);
                    }
                });
                if (t != null) failures.add(t);
            }
        }

        // Multi-column: 2 and 3 columns, mixed directions; entry 0 = priority 1.
        List<List<SortSpec>> combos = List.of(
                List.of(new SortSpec(date, false), new SortSpec(no, true)),
                List.of(new SortSpec(site, true), new SortSpec(date, false), new SortSpec(no, true)));
        for (List<SortSpec> combo : combos) {
            String label = "Multi-column order by " + describe(combo);
            Throwable t = StepExecutor.stepSoft(label + " — validated against " + view, () -> {
                boolean wasSiteVisible = list.isColumnVisible(site);
                try {
                    if (!wasSiteVisible) list.showColumn(site);
                    Assert.assertTrue(GridColumnMenu.sortByPriority(combo), "sortByPriority did not apply " + label);
                    list.resetToFirstPageIfEnabled();
                    assertLeadingSort(combo);
                    ListQuerySpec spec = gridSorted(list, scope);
                    List<IVoucherListColumn> cols = new ArrayList<>();
                    for (SortSpec s : combo) cols.add(s.column());
                    validate(label, "Sort keys in priority order: " + describe(combo), list, scope, spec, cols);
                    for (int i = 0; i < combo.size(); i++) {
                        Assert.assertEquals(GridColumnMenu.getMultiSortOrder(combo.get(i).column()).orElse(-1),
                                Integer.valueOf(i + 1), "priority badge of " + combo.get(i).column().headerText());
                    }
                    verifyGridState(label + " — after the sort", list, scope);
                    ExtentLogger.passWithScreenshot(label);
                } finally {
                    if (!wasSiteVisible && list.isColumnVisible(site)) list.hideColumn(site);
                }
            });
            if (t != null) failures.add(t);
        }

        // Cap: more than the configured max must be rejected up front.
        int cap = ConfigFactory.getConfig().gridMultiSortMaxColumns();
        if (cap < 4) {
            Throwable t = StepExecutor.stepSoft("Multi-sort beyond " + cap + " columns is rejected", () -> {
                List<SortSpec> four = List.of(new SortSpec(site, true), new SortSpec(date, true),
                        new SortSpec(no, true), new SortSpec(CommonVoucherListColumn.CREATED_ON, true));
                Assert.assertThrows(IllegalArgumentException.class, () -> GridColumnMenu.sortByPriority(four));
                ReportLogger.pass("4-column sort rejected (cap=" + cap + ").");
            });
            if (t != null) failures.add(t);
        }
        assertNoNewFailures(failures, "order-by");
    }

    /**
     * The sort the grid is showing right now — EVERY sorted column with its (1)/(2)/(3) priority and direction —
     * as a {@link ListQuerySpec}. The grid always keeps up to three sorters (earlier choices queue behind the
     * column just sorted) and reloads with whatever the user last saved, so the expected row order must be built
     * from all of them, not from the one column a step happened to click.
     */
    private static ListQuerySpec gridSorted(VoucherListPageBase<?, ?, ?, ?, ?> list, Scope scope) {
        ListQuerySpec spec = ListQuerySpec.create();
        List<IVoucherListColumn> known = list.getMainGrid().allColumns();
        for (GridColumnMenu.SortState s : GridColumnMenu.readSortState()) {
            IVoucherListColumn col = known.stream().filter(c -> c.headerText().equalsIgnoreCase(s.headerText())).findFirst()
                    .orElseThrow(() -> new IllegalStateException("Grid is sorted by [" + s.headerText() + "], which is not a known " + scope.domainKey() + " column"));
            spec.orderBy(requireProperty(scope, col), s.direction().startsWith("asc"));
        }
        return spec;
    }

    /** The first {@code expected.size()} sorters of the grid must be exactly {@code expected}, in order. */
    private static void assertLeadingSort(List<SortSpec> expected) {
        List<GridColumnMenu.SortState> grid = GridColumnMenu.readSortState();
        for (int i = 0; i < expected.size(); i++) {
            SortSpec want = expected.get(i);
            Assert.assertTrue(i < grid.size(), "Grid shows " + grid.size() + " sorter(s); expected [" + want.column().headerText() + "] at priority " + (i + 1));
            GridColumnMenu.SortState got = grid.get(i);
            Assert.assertEquals(got.headerText().toLowerCase(), want.column().headerText().toLowerCase(), "column at sort priority " + (i + 1));
            Assert.assertEquals(got.direction().startsWith("asc"), want.ascending(), "direction of [" + want.column().headerText() + "]");
        }
        ReportLogger.pass("Grid sort priorities lead with: " + expected.stream()
                .map(s -> s.column().headerText() + (s.ascending() ? " asc" : " desc")).collect(Collectors.joining(", ")));
    }

    // ── Saved grid state (gridstate) ─────────────────────────────────────────────────

    /**
     * Compares the sort the grid shows now (which columns carry (1)/(2)/(3), ascending/descending) with the
     * state the UI saved for this user and screen in {@code gridstate} ({@code userid} + {@code statekey}
     * from {@link FinListScreen#gridStateKey()}). The save is asynchronous, so the saved row is re-read until it
     * equals the grid or the ExtJS wait ends; the report shows how long it took and both sides, in priority order.
     */
    private static void verifyGridState(String label, VoucherListPageBase<?, ?, ?, ?, ?> list, Scope scope) {
        List<GridColumnMenu.SortState> grid = GridColumnMenu.readSortState();
        List<IVoucherListColumn> known = list.getMainGrid().allColumns();
        List<String[]> gridSide = new ArrayList<>();   // {property, ASC|DESC, column header}
        for (GridColumnMenu.SortState s : grid) {
            IVoucherListColumn col = known.stream().filter(c -> c.headerText().equalsIgnoreCase(s.headerText())).findFirst().orElse(null);
            String property = col == null ? null : propertyOf(scope, col);
            gridSide.add(new String[]{property == null ? "?" + s.headerText() : property,
                    s.direction().startsWith("asc") ? "ASC" : "DESC", s.headerText()});
        }

        long startedAt = System.currentTimeMillis();
        List<FinVoucherListQuery.SavedSort> saved = null;
        boolean same = false;
        long deadline = startedAt + GRID_STATE_SAVE_WAIT_MS;
        do {
            saved = FinVoucherListQuery.gridStateSorters(scope.hrdempCode(), scope.screen().gridStateKey());
            same = saved != null && sameSort(gridSide, saved);
            if (same) break;
            try { Thread.sleep(1000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
        } while (System.currentTimeMillis() < deadline);
        long waitedMs = System.currentTimeMillis() - startedAt;

        List<String[]> table = new ArrayList<>();
        table.add(new String[]{"Priority", "Grid column", "Grid direction", "Saved property (gridstate)", "Saved direction", "Match"});
        int rows = Math.max(gridSide.size(), saved == null ? 0 : saved.size());
        for (int i = 0; i < rows; i++) {
            String[] g = i < gridSide.size() ? gridSide.get(i) : null;
            FinVoucherListQuery.SavedSort s = saved != null && i < saved.size() ? saved.get(i) : null;
            boolean ok = g != null && s != null && g[0].equalsIgnoreCase(s.property()) && g[1].equals(s.direction());
            table.add(new String[]{String.valueOf(i + 1), g == null ? "—" : g[2], g == null ? "—" : g[1],
                    s == null ? "—" : s.property(), s == null ? "—" : s.direction(), ok ? "OK" : "MISMATCH"});
        }
        ReportLogger.infoLabeledTable("Grid state — " + label + " (gridstate: userid " + scope.hrdempCode()
                + ", statekey '" + scope.screen().gridStateKey() + "', "
                + (saved == null ? "NO saved row" : "saved after " + waitedMs + " ms") + ")", table.toArray(new String[0][]));
        StepSummaryBuffer.record("Grid state [" + label + "]: grid " + describeSort(gridSide) + " vs saved "
                + (saved == null ? "(no row)" : describeSort(saved.stream().map(s -> new String[]{s.property(), s.direction(), s.property()}).toList())), same);
        Assert.assertNotNull(saved, "No gridstate row for userid " + scope.hrdempCode() + " and statekey '"
                + scope.screen().gridStateKey() + "' after " + waitedMs + " ms — the UI did not save the grid state.");
        Assert.assertTrue(same, "Saved grid state differs from the grid after " + waitedMs + " ms: grid "
                + describeSort(gridSide) + " vs saved " + describeSort(saved.stream()
                .map(s -> new String[]{s.property(), s.direction(), s.property()}).toList()));
    }

    private static boolean sameSort(List<String[]> grid, List<FinVoucherListQuery.SavedSort> saved) {
        if (grid.size() != saved.size()) return false;
        for (int i = 0; i < grid.size(); i++) {
            if (!grid.get(i)[0].equalsIgnoreCase(saved.get(i).property()) || !grid.get(i)[1].equals(saved.get(i).direction())) return false;
        }
        return true;
    }

    private static String describeSort(List<String[]> sorts) {
        return sorts.isEmpty() ? "(none)" : sorts.stream().map(s -> s[0] + " " + s[1]).collect(Collectors.joining(", "));
    }

    // ── Validation core ──────────────────────────────────────────────────────────────

    /** Waits until the grid's total equals the expected total for {@code spec} (the filter commit is async). */
    private static void awaitGridSettled(VoucherListPageBase<?, ?, ?, ?, ?> list, Scope scope, ListQuerySpec spec) {
        long expected = FinVoucherListQuery.fetch(scope.view(), scope.hrdempCode(), scope.ouCode(), spec, 0, 1).total();
        try {
            VoucherListGridReader.waitForTotal(list.getGridFooter(), n -> n == expected);
        } catch (org.openqa.selenium.TimeoutException e) {
            ReportLogger.info("Grid total did not reach the expected " + expected + " within the ExtJS wait — comparing as shown.");
        }
    }

    /**
     * Reads the grid (total + {@code columns} over the first {@link #MAX_PAGES} pages), computes the expected
     * rows for {@code spec} from the database, reports both side by side, and fails on any difference.
     */
    private static void validate(String title, String applied, VoucherListPageBase<?, ?, ?, ?, ?> list, Scope scope,
                                 ListQuerySpec spec, List<IVoucherListColumn> columns) {
        int pageSize = firstPageSize(list);
        validateWindow(title, applied, list, scope, spec, columns, MAX_PAGES, 0, Math.max(1, MAX_PAGES * Math.max(pageSize, 1)));
    }

    /**
     * Validates ONE grid page against the same page of the expected data: page {@code pageNo} (1-based) holds
     * database rows [(pageNo-1)*pageSize, pageNo*pageSize). Returns the rows the grid showed so callers can
     * also compare separate visits to the same page.
     */
    private static List<List<String>> validatePage(String title, String applied, VoucherListPageBase<?, ?, ?, ?, ?> list,
                                                   Scope scope, ListQuerySpec spec, List<IVoucherListColumn> columns,
                                                   int pageNo, int pageSize) {
        return validateWindow(title, applied, list, scope, spec, columns, 1, (pageNo - 1) * pageSize, pageSize);
    }

    private static List<List<String>> validateWindow(String title, String applied, VoucherListPageBase<?, ?, ?, ?, ?> list,
                                                     Scope scope, ListQuerySpec spec, List<IVoucherListColumn> columns,
                                                     int pagesToRead, int offset, int limit) {
        long actualTotal = VoucherListGridReader.readTotal(list.getGridFooter());
        List<List<String>> actualRows = actualTotal == 0 ? List.of()
                : VoucherListGridReader.readRows(list.getGridFooter(), columns, pagesToRead);
        FinVoucherListQuery.Result expected =
                FinVoucherListQuery.fetch(scope.view(), scope.hrdempCode(), scope.ouCode(), spec, offset, limit);

        List<String> headers = new ArrayList<>();
        List<ListAssertions.Kind> kinds = new ArrayList<>();
        List<String> props = new ArrayList<>();
        for (IVoucherListColumn c : columns) {
            headers.add(c.headerText());
            kinds.add(kindOf(c));
            props.add(requireProperty(scope, c).toLowerCase());
        }
        List<List<String>> expectedRows = new ArrayList<>();
        List<List<Boolean>> matches = new ArrayList<>();
        for (int r = 0; r < expected.rows().size(); r++) {
            java.util.Map<String, Object> dbRow = FinVoucherListQuery.lower(expected.rows().get(r));
            List<String> shown = new ArrayList<>();
            List<Boolean> rowMatch = new ArrayList<>();
            for (int c = 0; c < columns.size(); c++) {
                Object value = dbRow.get(props.get(c));
                shown.add(display(value));
                rowMatch.add(r < actualRows.size() && ListAssertions.valuesEqual(kinds.get(c), value, actualRows.get(r).get(c)));
            }
            expectedRows.add(shown);
            matches.add(rowMatch);
        }
        // Rows present in the grid beyond the expected window need a (false) match row each.
        for (int r = expectedRows.size(); r < actualRows.size(); r++) {
            matches.add(java.util.Collections.nCopies(columns.size(), false));
        }

        List<String> mismatches = ListValidationReporter.report(new ListValidationReporter.Validation(
                title, applied + "  [" + spec.describe() + "]",
                scope.view() + " INNER JOIN hrdemp_ou (user " + scope.hrdempCode() + ", OU " + scope.ouCode() + ")",
                expected.sql(), expected.total(), actualTotal, headers, expectedRows, actualRows, matches));
        Assert.assertTrue(mismatches.isEmpty(), title + ": " + mismatches.size() + " mismatch(es); first: "
                + (mismatches.isEmpty() ? "" : mismatches.get(0)));
        return actualRows;
    }

    private static int firstPageSize(VoucherListPageBase<?, ?, ?, ?, ?> list) {
        String text = list.getGridFooter().getDisplayingTextIfPresent();
        Matcher m = DISPLAYING_RANGE.matcher(text == null ? "" : text);
        return m.find() ? Integer.parseInt(m.group(2)) - Integer.parseInt(m.group(1)) + 1 : 0;
    }

    private static ListAssertions.Kind kindOf(IVoucherListColumn column) {
        return switch (column.dataType()) {
            case DATE -> ListAssertions.Kind.DATE;
            case DECIMAL, INTEGER -> ListAssertions.Kind.NUMBER;
            default -> ListAssertions.Kind.TEXT;
        };
    }

    private static String display(Object value) {
        if (value == null) return "";
        if (value instanceof java.sql.Timestamp ts) return ts.toLocalDateTime().toLocalDate().toString();
        return value.toString();
    }

    /** A middle slice of a real value (so the filter must match "anywhere", not just the start). */
    private static String partOf(String value) {
        String v = value.trim();
        if (v.length() <= 4) return v;
        int start = Math.max(1, (v.length() - 4) / 2);
        String slice = v.substring(start, Math.min(v.length(), start + 4));
        return slice.isBlank() ? v : slice;
    }

    // ── Column ↔ property mapping (enum, reviewed like code) ───────────────────────────────────

    private static String enumName(IVoucherListColumn column) {
        return column instanceof Enum<?> e ? e.name() : column.headerText();
    }

    private static String propertyOf(Scope scope, IVoucherListColumn column) {
        return com.gsl.enums.ListViewColumn.propertyOf(scope.screen(), enumName(column));
    }

    private static String requireProperty(Scope scope, IVoucherListColumn column) {
        String p = propertyOf(scope, column);
        if (p == null) {
            throw new IllegalStateException("No property mapping for " + scope.domainKey() + "." + enumName(column)
                    + " in com.gsl.enums.ListViewColumn");
        }
        return p;
    }

    private static String describe(List<SortSpec> combo) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < combo.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(i + 1).append(':').append(combo.get(i).column().headerText())
                    .append(combo.get(i).ascending() ? " asc" : " desc");
        }
        return sb.toString();
    }
}
