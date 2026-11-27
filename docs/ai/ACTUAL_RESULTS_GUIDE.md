# Actual Results: how to add it for a new test case

Every new test must produce an **Actual Results** section in the Extent report on **pass and fail**. It is the observed side of the Expected Results table and is what a reviewer reads first to see what the application really did. It is easy to forget because the test body never mentions it: nothing renders unless three pieces line up (accumulator, renderer, registered reporter). This guide explains the pipeline, a decision tree for which case you are in, and a step-by-step recipe.

Adding a section or field to an **existing** test's Actual Results: [EXTEND_EXISTING_TEST_GUIDE](EXTEND_EXISTING_TEST_GUIDE.md). Related: [NEW_TEST_FROM_SCRATCH_GUIDE](NEW_TEST_FROM_SCRATCH_GUIDE.md) Step 7, [LOGGING_AND_REPORTING](../execution/LOGGING_AND_REPORTING.md), [UI_VALIDATION_STANDARDS](../ui/UI_VALIDATION_STANDARDS.md), [DATABASE_GUIDELINES](../data/DATABASE_GUIDELINES.md), [utility-layering](../conventions/utility-layering.md).

## 1. What it is (and is not)
| Report piece | Created by | When |
|---|---|---|
| **Expected Results** (header table) | `*ExtentDescriptionLogger` (e.g. `GeneralVoucherExtentDescriptionLogger.log(data)`, built on `VoucherExtentDescriptionLogger`) | start of the test body |
| Validation steps (`UI Validation`, `Database Validation`, `API Validation`, snapshot) | validators + `StepExecutor` soft steps | during the flow |
| **Actual Results** | `ActualResultsLogger.flushToReport()` reading `ActualResultsHolder` | **listener tail**, after `Test Result`, on pass and fail |

Actual Results does not run validations. It only **renders data that validators and flow steps already deposited** (voucher header, DB rows, UI values read back, API read-back rows, UI-contract results), compares expected vs actual per row (Field / Expected / Actual / Status), and shows a Summary + Exceptions card. Statuses: `PASS`, `FAIL`, `SKIP`, `KNOWN_ISSUE` (`FoldableSectionRenderer.Status`).

## 2. The three-part pipeline (verified in code)
```mermaid
flowchart LR
    A[Test / flow / validators] -- deposit before asserting --> B[ThreadLocal accumulator<br/>ActualResultsHolder.get]
    C[TestListener.onTestSuccess / onTestFailure] -- DomainReporterRegistry.resolve(result.getParameters()) --> D[DomainReporter]
    D -- onTestSuccess / onTestFailure --> E[ActualResultsLogger.flushToReport]
    B --> E
    E --> F[StepExecutor.step 'Actual Results' -> Extent HTML]
    D -- finally --> G[accumulator.resetAccumulator]
```
1. **Accumulator** - `com.gsl.reports.ActualResultsHolder` (`@Data`, `implements contract.TestResultsAccumulator`), one per thread via `ActualResultsHolder.get()` / `clear()` / `resetAccumulator()`. Validators write into it **right after fetching and before any assertion**, so it is populated even when the assertion throws.
2. **Renderer** - `com.gsl.reports.ActualResultsLogger`. `flushToReport()` wraps everything in `StepExecutor.step("Actual Results", ...)`; the negative scenario (`holder.isNegativeScenario()`) renders a fixed table via `ExtentLogger.infoTable`, otherwise `buildPositiveHtml` builds foldable sections (`FoldableSectionRenderer`) with Field / Expected / Actual / Status rows. A rendering failure is logged (`Log.warn`) and never fails the test.
3. **Wiring** - `com.gsl.reports.contract.DomainReporter` implementations are registered once in `TestListener.onStart` (`DomainReporterRegistry.register(new FinanceDomainReporter())`). At test end the listener calls `DomainReporterRegistry.resolve(result.getParameters())` and `r.onTestSuccess(r.getAccumulator())` / `onTestFailure(...)`. **A reporter is chosen by the test method's parameter types**: `FinanceDomainReporter.supports(params)` is true only if one parameter is a `MergedFinanceApVoucherData`, `MergedFinanceArVoucherData` or `MergedFinanceGeneralVoucherData`. A test whose DTO no registered reporter supports gets no Actual Results, no rich title sentence, and no domain description.

`FinanceDomainReporter` also provides `buildSentence` / `buildRichName` (the `[<TestCaseId>-NN] ... [i/n]` title text). Both are part of the same contract.

## 3. Which case are you in?
```mermaid
flowchart TD
    A[New test case] --> B{Parameter DTO already supported by a registered DomainReporter?}
    B -- yes: new scenario of AP/AR/GV --> C[Case A: reuse holder + renderer]
    B -- no, but voucher-like Finance DTO --> D[Case B: extend FinanceDomainReporter]
    B -- no, new domain or master e.g. Vendor / Sub-Ledger --> E[Case C: new holder + renderer + DomainReporter]
```

### Case A - new scenario of an existing voucher domain (AP / AR / GV)
Nothing to register. Make sure the holder is seeded and the validators deposit:
1. In the test body (see `CreateGeneralVoucher`): `ActualResultsHolder.get().setVoucherType("GV"); ActualResultsHolder.get().setTestData(data);` (`"AR"` / `"AP"` / `"GV"` - the **short code**; `GeneralVoucherDbValidator` documents that `"GENERAL"` silently falls into the AR/AP branch).
2. Log Expected Results through the existing `*ExtentDescriptionLogger`.
3. Reuse the existing leveled DB validator (`GeneralVoucherDbValidator`, `APVoucherDbValidator`, `ARVoucherDbValidator`); it deposits `voucherNo`, `header`, `detRowCount`, `postEntries`, `tagCount`/`costTagEntries`, `paymentModeActual`, cheque rows, etc.
4. Negative scenario: `holder.setNegativeScenario(true)`; the renderer then shows the fixed negative table (every DB table expected untouched; expected UI message taken from the DTO's `getExpectedValidation().expectedMessage()`).
5. API run (no browser): `setApiRun(true)`; the "UI" columns then mean a read-back, and browser-only sub-sections are skipped. With `db.available=no`, deposit `setApiValidationRows(...)`, `setApiValidationSource(...)`, `setApiValidationTitles(...)` so an "API Validation" section is rendered.
6. If the new scenario produces data the holder cannot carry yet, add a field (Case B step 2) and a section.

### Case B - a new voucher-like Finance DTO
1. Add the DTO to `FinanceDomainReporter`: `supports`, `extractTestData`, `buildSentence` (new `*DescriptionBuilder`), `buildRichName`.
2. Add holder fields to `ActualResultsHolder` (initialise "not reached" sentinels, e.g. `int x = -1`, `null` for objects, as the existing `detRowCount = -1`, `tagCount = -2` do).
3. Teach the renderer: `extractExpected(h)` and `buildNegativeTable(h)` branch on the DTO type; add a `build<Section>` method called from `buildPositiveHtmlBody` and wrap it in `FoldableSectionRenderer.sectionOpen/sectionClose`.
4. **Extend `isCompletelyUntouched(h)`** with any new field that can be the only one populated. If it is not listed there, a test that touches only the new field renders the single line "Actual Results - not applicable" instead of your section.

### Case C - a brand-new domain or master (e.g. Vendor / Sub-Ledger, Account Group)
Vendor/sub-ledger **now has this sibling set on disk** (read 2026-11-24, not run live): `SubLedgerActualResultsHolder` and `SubLedgerActualResultsLogger` (`com.gsl.reports.master`), `SubLedgerDomainReporter` (`supports` any `SubLedgerData`; registered in `TestListener.onStart` right after `FinanceDomainReporter`) and `SubLedgerExtentDescriptionLogger` (Expected Results). Copy that pattern for the next master. **Verified caveats:** `SubLedgerDbValidator` deposits constants (`setChildTablesVerified(true)`, `setDomainSettingsVerified(true)`), `SubLedgerActualResultsLogger` renders the Level 2 and Level 3 rows as hard-coded `Status.PASS` and its UI "Actual" column just repeats Expected, so Actual Results can show green for things that were not checked; the deposit calls are wrapped in `catch (Exception ignored)`. Fix list: [DATABASE_GUIDELINES](../data/DATABASE_GUIDELINES.md) 8.1c. Do not put master fields into the voucher `ActualResultsHolder`. For a **new** domain create a sibling set the same way, keeping `TestListener` free of domain imports:

| Piece | Class (Vendor/sub-ledger instance exists; for a new domain the names are proposals) | Responsibility |
|---|---|---|
| Accumulator | `<Domain>ResultsHolder implements TestResultsAccumulator` | ThreadLocal `get()` / `resetAccumulator()`, fields with "not reached" defaults |
| Renderer | `<Domain>ActualResultsLogger` + `TestResultsRenderer` | builds sections; `StepExecutor.step("Actual Results", ...)`; fail-soft |
| Reporter | `<Domain>DomainReporter implements DomainReporter` | `supports` by DTO type, `extractTestData`, `buildSentence`, `buildRichName`, `getAccumulator`, `onTestSuccess/onTestFailure` (reset in `finally`) |
| Registration | one line in `TestListener.onStart` after `DomainReporterRegistry.register(new FinanceDomainReporter())` | |

Prerequisite (`TODO(verify)` with the owner before coding): the row/tally helpers `row`, `rowHtml`, `flagRow`, `tally`, `esc`, `matchExact` and the `Tally`/`FAILURES_ONLY` ThreadLocals in `ActualResultsLogger` are `private`. A second renderer must not copy them (see [no-duplication](../conventions/no-duplication.md)). Extract the generic mechanics (table/row HTML, Status badges, tally, FAILURES_ONLY handling) into a shared class in `com.gsl.reports` that takes only strings and `Status`, leave the voucher sections in `ActualResultsLogger`, and put the master sections in the new renderer ([utility-layering](../conventions/utility-layering.md)). `Status` and `badge(Status)` are already public in `FoldableSectionRenderer`.

## 4. Step-by-step recipe (all cases)
1. **List what a reviewer must see** for this test (identity, the saved record per DB table, values read back from UI/API, side effects such as `finpost` rows or cheque book). One section per table/area. Use the screenshots and use-case md as the source, not guesses.
2. **Define holder fields** (Case B/C). Each field gets a default meaning "not reached" so a skipped step shows `SKIP`, not a false pass.
3. **Seed identity early** in the test body/flow: voucher or entity type, `testData`, `negativeScenario`, `apiRun`. Seed after the data is resolved and before the first step that can fail.
4. **Deposit before asserting** in validators and flow steps: fetch -> `holder.setX(...)` -> then assert (see `ChequeBookValidator`: `ActualResultsHolder.get().setChequeDet(chqDet)` before the soft assertion; `GeneralVoucherDbValidator`: `holder.setVoucherNo(...)`, `setPaymentModeActual(...)`, `getPaymentModeActualByLine().put(...)` reusing rows it already fetched - no extra DB call). Deposit on the **test's own thread**: the holder is a ThreadLocal, so a value deposited from a helper thread lands in a different (unused) holder.
5. **Render each section**: `FoldableSectionRenderer.sectionOpen(openAttr, "rs-sub", "", headerLabel(ICO_..., "Title", 8))` ... `sectionClose()`; table = `tableOpen()` + `headerRow("Field","Expected","Actual","Status")` + `row(field, expected, actual, status)` rows. Compute `status` with `matchExact` / `matchContains`, which return `SKIP` automatically when the actual is the `NOT_REACHED` sentinel. A known application defect is `KNOWN_ISSUE` with a note, not a `PASS`. Escape every dynamic string with `esc(...)`; format money with `fmtAmount(...)`.
6. **Honour the validation switches.** Sections belonging to an area are gated by `ValidationSwitches.mode(Area.UI|API|DB)` (`OFF` drops the section, `FAILURES_ONLY` keeps only Fail/Known-issue rows and drops sub-tables left empty, `FULL` shows all). The switches are `validation.<area>.enabled` (run) and `report.validation.<area>.enabled` (report detail); `db.available=no` forces DB off ([LOGGING_AND_REPORTING](../execution/LOGGING_AND_REPORTING.md)).
7. **Summary + Exceptions come for free** if every comparison goes through the shared `row` helpers: they feed the per-render `Tally` that fills the Summary/Exceptions cards. Rows built any other way are not counted.
8. **Register the reporter** (Case B: extend `FinanceDomainReporter`; Case C: new `<Domain>DomainReporter` + one `register` line in `TestListener.onStart`). Both `onTestSuccess` and `onTestFailure` must flush and call `resetAccumulator()` in `finally`.
9. **Pair it with Expected Results**: a `*ExtentDescriptionLogger` (e.g. `SubLedgerExtentDescriptionLogger` exists for sub-ledger) so Expected and Actual describe the same fields.
10. **Verify on a real run** (smallest run only, then re-run failed scenarios only): see section 6.

## 5. Skeleton for a new renderer (proposed, not existing code)
```java
// Case C sketch - class names are proposals; blocks used here exist: StepExecutor, ExtentLogger,
// FoldableSectionRenderer.{sectionOpen,sectionClose,headerLabel,ICO_TABLE,Status,badge}
public final class VendorActualResultsLogger {
    public static void flushToReport() {
        VendorResultsHolder h = VendorResultsHolder.get();
        if (h.isUntouched()) {                                  // mirror isCompletelyUntouched
            StepExecutor.step("Actual Results", () ->
                    ExtentLogger.info("Actual Results - not applicable (nothing was recorded)."));
            return;
        }
        StepExecutor.step("Actual Results", () -> {
            try {
                ExtentLogger.infoHtml(buildHtml(h));            // fail-soft: never throw from here
            } catch (Exception e) {
                Log.warn("[VendorActualResultsLogger] render failed: {}", e.getMessage());
            }
        });
    }
}
```
```java
// DomainReporter shape (real contract, com.gsl.reports.contract.DomainReporter)
public boolean supports(Object[] params)          { return Arrays.stream(params).anyMatch(p -> p instanceof MergedProcurementVendorData); }
public Object  extractTestData(Object[] params)   { /* first matching DTO */ }
public String  buildSentence(Object testData)     { /* title text or null */ }
public String  buildRichName(Object testData)     { /* null when it is just the method name */ }
public TestResultsAccumulator getAccumulator()    { return VendorResultsHolder.get(); }
public void onTestSuccess(TestResultsAccumulator a) { try { RENDERER.flush(a); } finally { a.resetAccumulator(); } }
public void onTestFailure(TestResultsAccumulator a) { try { RENDERER.flush(a); } finally { a.resetAccumulator(); } }
```
`MergedProcurementVendorData` (`com.gsl.testdata.dto`) is the Vendor DTO today; check which DTO your own test receives before using it.

## 6. Done when
- [ ] The report shows an **Actual Results** node after `Test Result` for a **passing** run and for a **failing** run (force one failure in the smallest run to see it).
- [ ] The values match what the DB/UI/API really contain (spot-check one row against the DB).
- [ ] A step that was not reached shows `SKIP`/"- (not reached)", not PASS.
- [ ] With `report.validation.db.enabled=no` only failed rows remain; with the switch off at framework level the section is absent.
- [ ] A second test on the same thread does not show the previous test's data (holder reset in `finally`).
- [ ] A negative scenario renders the negative table (if the domain has one).
- [ ] No domain DTO import was added to `TestListener`; no renderer helper was copy-pasted.
- [ ] Checklists updated: [IMPLEMENTATION_CHECKLIST](IMPLEMENTATION_CHECKLIST.md), [VALIDATION_CHECKLIST](VALIDATION_CHECKLIST.md).

## 7. Anti-patterns
- Depositing after the assertion (a failing test then shows "not reached" for the very values that explain the failure).
- Static/shared state instead of the ThreadLocal holder; or forgetting `resetAccumulator()` in `finally` (data leaks into the next test on that thread).
- Seeding `voucherType` with `"GENERAL"` instead of `"GV"`.
- Adding a holder field without adding it to `isCompletelyUntouched`.
- Building HTML without `esc(...)`; throwing from rendering; rendering rows outside the shared row helper (not counted in the Summary).
- Pulling master/sub-ledger fields into the voucher holder or importing domain DTOs into `TestListener`.
- Treating the section as a validator: assert in validators, render in the logger.

## Source of Truth
`com.gsl.reports.ActualResultsHolder`, `ActualResultsLogger`, `FinanceDomainReporter`, `FoldableSectionRenderer`, `com.gsl.reports.contract.{DomainReporter,DomainReporterRegistry,TestResultsAccumulator,TestResultsRenderer}`, `com.gsl.listeners.TestListener` (register in `onStart`, resolve in `onTestSuccess`/`onTestFailure`), `com.gsl.validation.ValidationSwitches`, `GeneralVoucherDbValidator`, `ChequeBookValidator`, `CreateGeneralVoucher` (read 2026-11-23).

## Status
Cases A and B verified against the code by reading; Case C (new holder/renderer/reporter) has one on-disk instance (the sub-ledger trio, read 2026-11-24) whose Level 2/3 and UI rows are hard-coded; the shared-helper extraction has not been done (the sub-ledger logger has its own copies). Nothing here was run live.

## Last Reviewed
2026-11-23

## Names in brackets and the creation_dt row
The Actual column of DB-derived rows shows the raw code **plus its resolved name** (`admsite_code_owner = 1  (Hena Embroidery)`, `glcode = 7  (Cash Main)`): deposit the raw values in the holder and resolve names in the renderer through JDBI DAOs or the owning enum, fail-soft (`ActualResultsLogger.resolveOwnerSite`, `resolveCashBankGl`, `resolveGlName`, `resolveSiteName`). The `creation_dt` row compares the UI save time (`saveStartTime`, captured right before the Save click) with the DB value: validators deposit `setSaveStartTime`, `setCreationDtDelaySeconds`, `setCreationDtToleranceSeconds` before asserting, and the row renders `saved at HH:mm:ss (within Ns)` / `Ns delay — within Ns tolerance`. The tolerance is `FinanceConfig.dbCreationTolerance()` (`db.creation.tolerance`), never a literal. Rules and recipe: [DATABASE_GUIDELINES](../data/DATABASE_GUIDELINES.md) 8.1a-8.1b.

## Audit data in Actual Results
Create deposits the resolved audit state with `ActualResultsHolder.get().setAuditState(auditState)` (an `AuditStateSummary`, resolved before Save); `ActualResultsLogger.buildAuditStateSummaryLine` renders one line in the "DB Validation" section (`✓ active` / `— not audited` / `(trigger disabled)`). That line is **GV-specific** (hard-codes `finvchmain, finvchdet, finpost, fincosttag`). API audit rows ("Audit ·" groups from `GeneralVoucherApiAuditChecks`) are deposited via `ApiValidationReporter.append` into `apiValidationRows` and render in the "API Validation" section. Edit/Delete/Revert show the audit state through `logTable(...)` and the snapshot's own "Audit Trail" table. See [AUDIT_CHECK_GUIDE](AUDIT_CHECK_GUIDE.md).

## Known Gaps
`TODO(verify)`: whether the late-reporter path in `TestListener` (around the `lateReporter` lookup) needs anything extra for a new reporter; which helpers the shared-extraction should expose; whether Vendor and the other sub-ledger kinds should share one holder/renderer (likely, via `SubLedgerData`) or one each. Master Actual Results renders, but with constant/hard-coded rows (see Case C caveats and DATABASE_GUIDELINES 8.1c).
