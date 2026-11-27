# UI validation: one common stage for every voucher

Every voucher's UI validation goes through `com.gsl.validation.ui.voucher.VoucherUiValidationStage`.
Nothing else orders checks or builds report nodes.

| Layer | Class | Owns |
|---|---|---|
| Stage | `VoucherUiValidationStage` | what is validated, in what order, under which report nodes; render / deferred render |
| Spec (data only) | `VoucherUiSpec` → `ApVoucherUiSpec`, `ArVoucherUiSpec` | domain, grid columns (+ DEFAULT/USER kind), extra fields, required flags, expected section state |
| Mechanics | `UiComponentValidator`, `VoucherGridChrome` | element type, before/after state, mandatory column, count pair, toolbar, footer, row buttons, label-driven fields, collapsible blocks |
| Baseline | `Finance/UiStyleBaseline.xlsx` | style values AND `ElementType`, `Mandatory`, `EnabledBeforeFill`, `EnabledAfterFill` per Component |
| Report | `UiValidationReporter` | tree of nodes, one group per component, OPEN/CLOSED badges |

## Rules
* A new validation is added once, in the stage (generic check in `UiComponentValidator`/`VoucherGridChrome`).
  A voucher opts in/out only through its spec. Never copy a check into one voucher's Add page.
* A new voucher = one `VoucherUiSpec` + one sheet in the baseline workbook.
* Expectations live in the workbook, not in code. A component with no baseline is a visible SKIP that shows the
  observed value (e.g. `not baselined — detected: Dropdown`) — copy it into the workbook to lock it in.
* Elements a voucher does not have (Adjust button, Adjustment Information block, ...) are SKIP "not present", never FAIL.

## Entry points
```java
VoucherUiValidationStage.forSpec(spec).blankForm(level, state, isEdit).finish();          // throws on FAIL
VoucherUiValidationStage.forSpec(spec).blankForm(level, state, isEdit).finishDeferred();  // parks FAILs
stage.headerFill(Runnable)                      // before/after of every Document Information field
stage.rowFlow(n, fillRow, selectLine, level)    // per row: footer count +1, row buttons, Narration/Sub Ledger Balance
                                                //          and Payment panel after line selection, block state change
```
`ApVoucherAdd#uiStage()` / `ArVoucherAdd#uiStage()` build the stage for their voucher.

## A new voucher = one `VoucherUiSpec` + one sheet
UI validation is part of adding any screen or test, not an optional extra.
1. Subclass `VoucherUiSpec` (data only; see `ApVoucherUiSpec`, `ArVoucherUiSpec`).
2. Give the Add page a lazy `uiStage()` (one instance per page, so blank-form snapshots survive to the after-fill call) and call `UiStyleScope.set(VoucherDomain.X)` in its constructor.
3. Add a sheet (named after the `VoucherDomain`) to `Finance/UiStyleBaseline.xlsx` in every `env/*` copy; rows come from observed live values. Missing rows show as visible SKIP.
4. Wire the flow in node order: `Capture blank-form UI state` after `Open Add Form`, then the real fill steps, then a soft `UI Validation` step before `Click Save`; `finalizeAsserts` surfaces the deferred results.

## A new master = one `SubLedgerUiSpec` + `SubLedger` sheet rows (Planned)
Master forms are tabbed windows, not grid vouchers, so they get their own stage kind: `SubLedgerUiSpec` (data only, one per domain) + `SubLedgerUiValidationStage`, plus rows in a new `SubLedger` sheet of the same workbook. Neither class nor the sheet exists yet; design in [SUBLEDGER_UI_VALIDATION_PLAN](../modules/master/SUBLEDGER_UI_VALIDATION_PLAN.md).

**Rule: one stage per kind; share plumbing (`UiComponentValidator`, `UiValidationReporter`, `UiStyleBaseline`), do not write a parallel validator.** A new screen kind adds a spec and a stage that orders its checks; it never copies mechanics, report rendering or baseline lookup. Generic checks needed by both kinds (for example tab state, option set) go into `UiComponentValidator`.
