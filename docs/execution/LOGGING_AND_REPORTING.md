# Logging and Reporting

## 1. Report locations
`FrameworkConstants`: `runId = yyyyMMdd_HHmmss` (one per JVM); run dir `<project>/reports/runs/<runId>`; `reports/latest/` refreshed on every flush.

Run directory: `index.html` (Extent Spark), `summary.html` (`SummaryReportBuilder`), `Voucher_Coverage_Results.xlsx`, `environment.json` (`runId, env, browser, targetOs, browserBuilds, versionDrift, sessionCap, suite, branch, machine, start, end`), `logs.zip`, `finance/<module>_<op>_<date>.html` shard reports, `live/run_delta.ndjson` (crash-safe, one JSON line per test), `screenshots/`, `html-captures/`, `snapshots/` (XLSX of full validation details).

`logs.zip` (`LogArchiver`): `business.log`, `ui-actions.log`, `db-validation.log`, `diagnostics.log`, `framework.log`, `trace.log` - only bytes appended since `markRunStart()`; rolled `*.log.gz` modified during the run go under `rolled/`. A past log-flood by `LoggingAspect` once lost `logs.zip`; do not add per-call logging in hot paths.

## 2. Logging
Log4j2 (`src/main/resources/log4j2.xml`), files under `logs/`.
| File | Logger | Notes |
|---|---|---|
| `framework.log` | `Framework`, `com.gsl`, `com.tests`, `MethodTrace`, `SystemOut`, Hikari (DEBUG, marked TEMPORARY) | async, `blocking=true`, 10 MB, 30 files |
| `trace.log` | `MethodTrace` | AOP call tree, 20 MB, 7 days |
| `business.log` | `Business` | 5 MB |
| `ui-actions.log` | `UIActions` | 10 MB |
| `db-validation.log` | `DBValidation` | 10 MB |
| `diagnostics.log` | `Diagnostics` | 10 MB |

Console pattern carries MDC `executionId, testName, testCaseId, testId, uiUser, browser, env`. Use `com.gsl.utils.Log` for framework logs and `ReportLogger`/`ExtentLogger`/`StepExecutor` for report entries. `LoggingAspect` (AspectJ, `META-INF/aop.xml`, includes `com.gsl..*` and `com.tests..*`; excludes reports, testdata, `ScreenshotUtils`, listeners) is woven by the `-javaagent` in `test.jvm.args`.

`LogCategory` (`com.gsl.enums`): debug categories hidden in Extent by default (`UI_ACTION, FIELD_ENTRY, FIELD_VALIDATION, NETWORK, PERF, RCA, SESSION, RECOVERY, CONTEXT_SWITCH, LOADER_WAIT`); always visible: `BUSINESS, VALIDATION, DB, JS, FRAMEWORK, API, NAVIGATION, MODULE, SUB_MODULE, MENU, SUB_MENU, TEST_STEP_STATUS, DATA_BACKFILL, VERIFICATION, POPUP`. `report.debugLogs.extentVisible=true` shows debug ones; file logs are unaffected. The enum is authoritative over comments in `report.properties`.

## 3. ExtentReports
`ExtentReport.initReports()` (Spark, UTF-8, `src/main/resources/report/sidebar-toggle.{css,js}`); one shared Extent instance; `ExtentManager` holds the per-thread `ExtentTest`; per-shard instances exist. `report.flush.batch.enabled=false` (default) flushes after every test; a shutdown hook flushes on exit. Steps: `StepExecutor.step/call/group/stepUnder` create collapsible nodes - **step names are a report contract; do not rename casually.**

Node structure:
- "Test Data Resolution" (foldable, `DbGatheringExtentLogger`) and "Database Data Gathering" (SQL buffered by `DbQueryBuffer`; keep SQL lines out of narrative lines - see the DB data source pattern).
- "API Validation": `ApiValidationReporter` tree (Check | Expected | Actual | Status), "API Test Data Gathering". `ActualResultsLogger` renders the end-of-test "Actual Results" (business data, DB tables such as `finvchmain`/`finpost`/`fincosttag`, UI/API results) from `ActualResultsHolder`, on both pass and fail. It only appears when validators deposit into the thread-local holder before asserting and a registered `DomainReporter` supports the test's DTO; **how to add it for a new test case: [ACTUAL_RESULTS_GUIDE](../ai/ACTUAL_RESULTS_GUIDE.md).**
- Audit nodes: `Audit State — Before Save` (summary line, Create), `BEFORE <op> — Audit State` (table, Edit/Delete/Revert), the "Audit Trail" table inside "Database Snapshot Validation", `API Audit Validation`, Delete's `Database Validation — Audit Trail`. Helper methods annotated `@AuditTrace` are logged by `AuditLoggingAspect` to `logs/db-validation.log` with `AUDIT-*` tags (`AUDIT-ACTUAL`, `-RECONCILE`, `-VERDICT`, `-EXPECTED`, `-CHAIN-CHECK`, `-SKIP`, `-TRIGGER-STATE`, `-EXCLUDE-RESOLVE`, `-ASSERT`, `-ERROR`). How to add them: [AUDIT_CHECK_GUIDE](../ai/AUDIT_CHECK_GUIDE.md).
- "Database Validation" (category "DB Validation"): leveled validators log via `DatabaseLogger`; see [DATABASE_GUIDELINES](../data/DATABASE_GUIDELINES.md) section 8.
- "UI Validation": `VoucherUiValidationStage` + `UiValidationReporter` (component groups, OPEN/CLOSED badges, grouped rows). Always soft; deferred and rendered once after the form fill. Baseline expectations in `Finance/UiStyleBaseline.xlsx`; see `docs/conventions/ui-validation-common-stage.md`.
- "Environment & Execution Configuration" table per test (`ReportConfigRenderer`).

### 3.1 Step mechanics
- `StepExecutor.step` throws on failure; `stepSoft` returns the `Throwable` instead (node still turns red); `group`/`stepUnder` make an empty parent node for per-row/per-panel grouping; `call` returns a value. `StepSummaryBuffer.record(fragment[, ok])` accumulates the green "Summary" box; `StepExecutor.renderSummaryAsChildNode` renders it as a trailing node. A `SkipException` turns a step red; `StepExecutor` has no skip or `Kind`. Page-object methods are not auto-reported (`LoggingAspect` only writes `trace.log`); steps are explicit in flow code.
- **Step title = name + duration.** `StepExecutor.step` renames the node on completion to `<name> (<duration>)` via `formatDuration` (`Nms` under 1 s, `Ns Nms` under 1 min, else `Nm Ns`), e.g. `Database Snapshot Validation (5s 699ms)`. Failed steps get the suffix too. Never match or assert on the bare step name in the HTML; the name in code is what you keep stable. Every node also carries the author and `User:<name>` category chips.
- **Sub-steps (child nodes) come from two different mechanisms, do not confuse them:**
  1. *Steps*: `StepExecutor.step/stepSoft/call` (own pass/fail, duration suffix, screenshot on failure, `StepSummaryBuffer` recap); `StepExecutor.group(name)` creates an empty container node and `stepUnder(parentNode, name, action)` attaches later steps to it (per-row / per-line grouping); `renderSummaryAsChildNode(heading)` renders the recap as the last child.
  2. *Content nodes*: `ExtentLogger.infoHtmlOnChildNode(nodeName, html)` creates a child node of the current step and puts one HTML widget in it; `passOnChildNode` / `failOnChildNode` / `skipOnChildNode(nodeName, message)` create a trailing PASS/FAIL/SKIP node. These have **no duration suffix and no step semantics**; each widget gets its own node on purpose (several `infoHtml` calls sharing one log table garbled the column-hiding CSS). Renderers such as `SnapshotValidationReporter`, `DbGatheringExtentLogger` and `ActualResultsLogger` use this.
- **`Database Snapshot Validation` sub-nodes (verified in `SnapshotValidationReporter.render`)**, in this order, all created with `infoHtmlOnChildNode` under the one soft step: `Validation Summary` -> `Exceptions` (only if a check failed) -> `Known Issues` (only if any) -> `Change Classification Summary` -> `Audit Trail` (only if audit checks exist) -> `Audit Trail — Field-Level Detail` (only if field-level audit checks exist) -> `Full Validation Details` (grouped per table). Column-by-column contents of `Audit Trail`, `Audit Trail — Field-Level Detail` and `Full Validation Details`: [AUDIT_CHECK_GUIDE](../ai/AUDIT_CHECK_GUIDE.md) section 6a. They are report content, not separate `StepExecutor` steps: do not write a `StepExecutor.step` for them, and keep these node names stable.
- **Soft validation steps** live in `VoucherSaveFlowSteps` (not `StepExecutor`): `softStep(ctx, name, Kind, action)` records a failure on `ctx` as one area; `Kind {UI, DATABASE, SNAPSHOT, OTHER}` and `CombinedValidationError` are in `com.gsl.validation`. `databaseValidation(ctx, validator)` is a `softStep(Kind.DATABASE)` gated by `ValidationSwitches.run(Area.DB)`. `finalizeAsserts` ("Finalize save assertions") throws ONE `CombinedValidationError` naming every failed area (deferred UI contract, soft steps, save-result soft assertions).

### 3.2 Ordered node tree for a GV create test (reference)
1. Root node (listener `TestListener`): title `[<TestCaseId>-NN] <sentence> [i/n]` (id = `@TestCaseId` + `%02d` invocation index; `[i/n]` = invocation index/total); correlation/profile/user lines.
2. `Login to Application`.
3. (DB/API source) `Test Data Gathering` / `API Test Data Gathering` with children "Test Data Resolution" and "SQL Queries Executed" (`DbGatheringExtentLogger.log(...)`, overloads for AR/AP/GV DTOs).
4. Flat on the root: header table + **Expected Results** (`*ExtentDescriptionLogger`: `VoucherExtentDescriptionLogger` subclasses `GeneralVoucher/ApVoucher/ArVoucherExtentDescriptionLogger`; `expectedRows(data)`).
5. Open list / Add form, fill steps (one per tab/section, each recording a `StepSummaryBuffer` line), `Click Save`, post-save dialogs, `Verify Save Result`, close page, `Logout (deferred)` (`VoucherSaveFlowSteps`).
6. Validation soft steps: optional "UI Validation", "Database Validation" (Levels 1-4), "Database Snapshot Validation" (`Kind.SNAPSHOT`), or with `db.available=no` "API Validation" / "API Audit Validation"; then `Finalize save assertions`.
7. Listener tail: `Test Result`, **Actual Results** (`ActualResultsLogger`), failure RCA banner, logs/diagnostics.

Step names are the report contract. `FinanceDomainReporter.supports(params)` is true only for the AP, AR and GV merged DTOs, so rich names/sentences/Actual Results apply only to them; `SubLedgerDomainReporter` (`com.gsl.reports.master`, registered in `TestListener.onStart` after `FinanceDomainReporter`) covers any `SubLedgerData` DTO (Vendor and the other sub-ledger masters); any other DTO must get its own reporter. Master sub-ledger tree: `CreateVendor` now uses `StepExecutor` steps, `DbGatheringExtentLogger` and `SubLedgerExtentDescriptionLogger` (`com.gsl.reports`), and `SubLedgerSaveFlowSteps` (`flow/master`) provides the save/validation steps (present on disk, uncommitted, not yet reviewed, not run live). `SubLedgerActualResultsHolder`, `SubLedgerActualResultsLogger` and `SubLedgerDomainReporter` (`com.gsl.reports.master`) now exist (read 2026-11-24); the master `Database Validation` step still prints flat `Level N` lines **without per-level summary boxes or data tables** ([DATABASE_GUIDELINES](../data/DATABASE_GUIDELINES.md) 8.1c). **Known gap:** `SubLedgerSaveFlowSteps` duplicates `softStep`/`finalizeAsserts` from `VoucherSaveFlowSteps` instead of sharing them (see [no-duplication](../conventions/no-duplication.md)); also Vendor has no `CoverageCatalog` row and no `SubLedgerExecutionGroup`. See [SUBLEDGER_REVIEW_AND_REVISED_PLAN](../modules/master/SUBLEDGER_REVIEW_AND_REVISED_PLAN.md) section 4.5.

### 3.3 UI Validation node tree for masters (classes on disk 2026-11-24; not verified live)
Today only the voucher tree exists (`VoucherUiValidationStage` via `UiValidationReporter.renderStepTree`). The sub-ledger master stage (`SubLedgerUiValidationStage`, on disk) renders under the same soft `UI Validation` step (after `Capture blank-form UI state` and the per-tab captures, before `Click Save`):
```text
UI Validation
├─ UI Validation Summary        (counts + baseline describe line)
├─ Known Issues                 (only if any)
└─ UI Full Validation Details
   ├─ Window                    (title)
   ├─ Header Information        (ID, Name, Alias)
   ├─ General / Procurement / Sales / Finance / Production / UDF   (one node per tab the domain has, with panel children)
   └─ Page Footer               (Save, Close)
```
Tabs a domain does not have are not rendered (not a skip); a tab disabled by design (Channel Procurement) is rendered and asserted from the baseline. **`nodeRank` note:** `UiValidationReporter.nodeRank` orders top-level nodes by title today (Document Information, other grid sections, Payment Information, Page Footer); the master node titles (`Window`, `Header Information`, tab names) must be added to it or the order is not stable. Design: [SUBLEDGER_UI_VALIDATION_PLAN](../modules/master/SUBLEDGER_UI_VALIDATION_PLAN.md) section 4.4.

`report.properties`: `report.api.log.body.max.chars=20000`, `report.api.body.maxChars/arrayItems(5)/maxCharsOnFailure(100000)`, `screenshot.retention.days=3`, `report.screenshots.mode=LAST|ALL`, `screenshot.max.per.test`, `report.amount.numbering.locale=en-IN`, `report.export.fullValidationXlsx.enabled=false`, `report.snapshotValidation.suppressUnchanged.enabled=true`, `report.validation.ui|api|db.enabled=yes`, `performance.timing.enabled`, `js.error.json.export.enabled` (`reports/js-errors/`). Framework `validation.*.enabled` decides whether a validation runs; `report.validation.*.enabled` decides how much shows.

### 3.4 Test title, description and Test Data box
How the node title/description are formed (`[<TestCaseId>-<NN>] <sentence> [i/n]`, rich-name description) and how the Test Data box should be structured for large data (sub-boxes per tab/section): [TEST_DESCRIPTION_AND_TEST_DATA_BOX_GUIDE](TEST_DESCRIPTION_AND_TEST_DATA_BOX_GUIDE.md).

> All Extent reports (main + shards) include the side-bar toggle at the top-left of the test-detail pane — see [report-sidebar-toggle.md](../conventions/report-sidebar-toggle.md).

## 4. Screenshots and failure artifacts
`ScreenshotUtils`/`ScreenshotPolicy` write to `reports/runs/<runId>/screenshots`. Mode `LAST` attaches only the final failure shot per test and deletes the rest. Failure bundle (`FailureBundleOrchestrator`, `com.gsl.diagnostics.section.*`): ActionTrail, ActivePopup, BrowserLog, DbState, DriverCapabilities, HtmlCapture, NetworkLog/Timing, PerformanceTiming, RemoteLog, RootCauseAttribution, StepTimeline, ThreadDump, UiComponent, WaitAnalysis and more. Switches in `diagnostics.properties` (`diagnostics.html.capture.on.element.failure`, `action.trail.capture.mode`, `step.timeline.*`, `wait.analysis.*`, `diagnostics.db.state.enabled`, `diagnostics.thread.dump.enabled`).

## 5. Root-cause categories (`RootCauseClassifier`)
First matching rule on the throwable message wins. CRITICAL: `UNEXPECTED_POPUP, APP_SAVE_REJECTED, DB_VALIDATION_FAILURE, JS_ERROR_BLOCKED_RENDER, SERVER_ERROR`. HIGH: `LIST_OPERATION_FAILED, EXTJS_MASK_BLOCKING, CLICK_INTERCEPTED, GRID_ROW_NOT_FOUND, TEST_DATA_PREREQUISITE, ELEMENT_NEVER_APPEARED, LOCATOR_MISMATCH, ASSERTION_FAILURE, ENVIRONMENT, FRAMEWORK_NPE`. MEDIUM: `UI_TIMEOUT, DOM_REBUILT, UI_CONTRACT_MISMATCH`. LOW: `UNKNOWN`.

## 6. Reading a report
Click the test case in the left "Tests" list: the **side bar hides automatically** (`sidebar-toggle.js` handles clicks on `.test-list .test-item`; state remembered in `localStorage` key `gslSidebarHidden`) so the wide Actual Results / validation tables get the full width. Use the blue **Show side bar** header button to bring it back (the floating **◀ Hide** button hides only the test list). Auto-hide applies to reports generated after 2026-11-23 and has not yet been checked in a browser. Start at the failure's category, then the step timeline and action trail, then the screenshot/html capture, then `logs.zip`. A "Test Data Resolution" skip is a data problem, not an app bug. Mask or timeout errors: capture state first; recurrence of a mask false positive after the `elementFromPoint` fix means real slowness, not detection.

## Source of Truth
`com.gsl.reports.*`, `com.gsl.diagnostics.*`, `com.gsl.listeners.TestListener`, `log4j2.xml`, `aop.xml`, `config/report.properties`, `config/diagnostics.properties`.

## Status
Partially Verified

## Last Reviewed
2026-11-20

## Known Gaps
- Title format and node order verified from `TestListener`/`VoucherSaveFlowSteps`/`GeneralVoucherPredicateFactory`; the `FinanceDomainReporter` sentence builder is not documented in detail.
- The "row-centric" UI report term is used in notes but not defined in code; the node structure above is what exists.
- Section 3.3 (master UI Validation tree and `nodeRank` additions) has classes on disk (`SubLedgerUiValidationStage`) but has not been verified in a live report; master DOM/labels are unverified.
- Sensitive-data masking rules for API logs are described in `docs/conventions/api-pojo-standard.md` but not re-verified here.
