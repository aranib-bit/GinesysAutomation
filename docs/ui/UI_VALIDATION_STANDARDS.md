# UI Validation Standards

Detail on the common stage: [ui-validation-common-stage](../conventions/ui-validation-common-stage.md) and [handover note](../handover/ui-validation-and-stability-2026-10-09.md). Reporting side: [LOGGING_AND_REPORTING](../execution/LOGGING_AND_REPORTING.md).

## 1. Assertions
- TestNG assertions / `SoftAssert` (AssertJ allowed). Voucher flows finish with `VoucherSaveFlowSteps.finalizeAsserts` and `UiFailureCollector.assertNoPending()`.
- UI contract validation is always **soft**: failures are collected (`UiFailureCollector`) and rendered as one "UI Validation" step; the test then fails at the end, not mid-flow.
- Never claim a test passes without having run it.

## 2. Common stage (`com.gsl.validation.ui.voucher.VoucherUiValidationStage`)
`forSpec(VoucherUiSpec).blankForm(level, state, isEdit)` -> `headerFill(Runnable)` -> `rowFlow(...)` -> `finish()` (throws on FAIL) or `finishDeferred()` (parks failures). Specs: `VoucherUiSpec`, `ApVoucherUiSpec`, `ArVoucherUiSpec`. Mechanics: `UiComponentValidator`; reporting: `UiValidationReporter`; levels: `UiValidationLevel` (e.g. `CONTRACT`). Facades expose `validateUiContract*` (GV) or `uiStage()` (AP/AR).

## 3. Style baseline in Excel
Expected font/colour/element-type/mandatory/enabled values live in `Finance/UiStyleBaseline.xlsx` (sheets `Common`, `GV`, `AR`, `AP`, `ReadMe`); path key `uiStyleBaselinePath` in `exceldata.properties`. Resolution order: voucher Component row, voucher Spec row, Common Component row, Common Spec row. A missing baseline is a visible **SKIP**, never a silent pass. The current voucher is set with `UiStyleScope.set(VoucherDomain.X)`. Observed live values are the baseline (do not invent expectations). Note: *style values* are data in Excel; *label text* is not (see [ENUM_AND_LABEL_STANDARDS](ENUM_AND_LABEL_STANDARDS.md)).

## 4. Kinds of validation
| Kind | How |
|---|---|
| Field/label/button style and state | `UiComponentValidator.validateLabel(...)` etc. via the stage |
| Success/error message | Read from `DocumentMessageBox`/`DocumentPopup`; text compared via enum/constant, not inline |
| Grid | `VoucherListGridReader`, `GridColumnMenu` read helpers; list-view verification vs NRV views (AP passing; GV/AR pending) |
| Computation (e.g. net amount) | `FIN-GV-UI-NET-AMOUNT` |
| UI vs DB / API | Snapshot diff (`com.gsl.validation.snapshot`) and DB/API validators; see [API_VALIDATION_STANDARDS](../api/API_VALIDATION_STANDARDS.md) |

## 5. Switches
`validation.ui.enabled` (framework: runs or not) and `report.validation.ui.enabled` (report: full tables or failed rows only). Details in [CONFIGURATION_AND_ENVIRONMENTS](../execution/CONFIGURATION_AND_ENVIRONMENTS.md).

## 6. Evidence
Failure screenshot (`report.screenshots.mode=LAST` default), HTML capture, action trail, `UiValidationReporter` node tree (group per component, OPEN/CLOSED badges). Known-issue rows use `UiKnownIssues`.

## 7. Rules
- Do not hide a failing check by relaxing the expectation; update the baseline only with observed live evidence.
- Do not mutate application state while validating.
- Add the new screen's spec to the common stage rather than writing a parallel validator.
- **UI validation is required for every new screen and test case**, voucher or master form: a data-only spec, the stage hooked into the flow in node order, baseline rows in `Finance/UiStyleBaseline.xlsx`, and the `UI Validation` report node. A plan or change that omits it is incomplete (see [NEW_TEST_FROM_SCRATCH_GUIDE](../ai/NEW_TEST_FROM_SCRATCH_GUIDE.md) Step 7).

## 8. Master / tabbed forms (classes on disk 2026-11-24, not verified live)
The stage above is voucher-shaped (`UiStyleScope` holds only a `VoucherDomain`; the workbook has no master sheet). The five sub-ledger masters (Vendor, Customer, Sub Ledger - Other, Sub Ledger - Employee, Channel) get the same validation through a **separate stage of their own kind** that shares the plumbing (`UiComponentValidator`, `UiValidationReporter`, `UiStyleBaseline`). Full design: [SUBLEDGER_UI_VALIDATION_PLAN](../modules/master/SUBLEDGER_UI_VALIDATION_PLAN.md). Update 2026-11-24: `SubLedgerUiSpec` (interface), `SubLedgerUiSpecRegistry` and `SubLedgerUiValidationStage` (`com.gsl.validation.ui.master`) and `SubLedgerMasterWindow.uiStage()` now exist, and `UiStyleScope.set(SubLedgerDomain)` selects the `SubLedger` sheet; the table below was the original design and may differ from the code (`TODO(verify)`).

| Piece | Designed shape (see update above) |
|---|---|
| Spec (data only) | `SubLedgerUiSpec` in `com.gsl.validation.ui.master`, one per domain: window title, `TabSpec` (key, label, locator, sub-tabs), `FieldSpec`, conditional fields, footer buttons |
| Stage | `SubLedgerUiValidationStage.forSpec(spec)` with `blankForm`, `tabFill(tab, Runnable, level)`, `afterFill`, `holdForFill`/`finishDeferred`; no-op when `ValidationSwitches.run(Area.UI)` is false; never toggles radios/checkboxes (tab switching is read-only navigation) |
| Scope | `UiStyleScope` generalised from `VoucherDomain` to a sheet name; `set(SubLedgerDomain)` selects sheet `SubLedger` plus a domain key; `set(VoucherDomain)` stays so GV/AR/AP are unchanged |
| Baseline | new sheet `SubLedger` in `Finance/UiStyleBaseline.xlsx` (same 14 columns) with components `<DOMAIN>.<COMPONENT>`; lookup `SubLedger` domain row, `SubLedger` plain row, then `Common` |
| New baseline columns | `Visible`, `Options`, `Placeholder`, `Tooltip`, `TabOrder` (to be added to `UiStyleBaseline`'s attribute header map) |
| New validator checks | tab presence/visible/enabled, combo option set (**proposed `validateOptionSet` against a contract enum, exact-set compare with `NEW_IN_APP`/`MISSING_IN_APP` rows, plus the blank-form **selected default** check `DEFAULT_CHANGED`: [DROPDOWN_OPTION_CONTRACT_GUIDE](DROPDOWN_OPTION_CONTRACT_GUIDE.md)**), placeholder, tooltip, tab order, radio element type, strict window title (none exist today in `UiComponentValidator`) |

Tab matrix (from the sub-ledger architecture doc; enabled/visible expectations live in the workbook, not in code):

| Domain | Tabs |
|---|---|
| Vendor | General, Procurement, Sales, Finance, Production, UDF |
| Customer | General, Procurement, Sales, Finance, UDF |
| Sub Ledger - Other / Employee | General, Finance, UDF |
| Channel | General, Procurement (**disabled by design**, asserted from the workbook, not skipped), Finance, UDF |

Report tree under `UI Validation`: `Window`, `Header Information`, one node per tab (with panels), `Page Footer`; see [LOGGING_AND_REPORTING](../execution/LOGGING_AND_REPORTING.md) section 3.3. Master DOM, labels and window titles are `TODO(verify)` until observed live; observed values become the baseline.

## Source of Truth
`com.gsl.validation.ui.*`, `com.gsl.validation.snapshot.*`, `UiStyleBaseline`, `docs/conventions/ui-validation-common-stage.md`.

## Status
Partially Verified. Round-2 UI validation was compiled and unit-tested but **not run live** per project notes; placeholder locators exist. Section 8 (master / tabbed forms) is **Planned**: no master-form UI validation code exists.

## Last Reviewed
2026-11-20

## Known Gaps
- `rowFlow` tests and GV migration to the common stage pending (project note 2026-10-06).
- "Row-centric" report layout is not named in code; describe it from the node tree.
- Master UI validation classes exist but have not been run live; whether the `SubLedger` baseline sheet and its new columns are populated in every env copy is `TODO(verify)`, and the two `UiStyleBaseline.xlsx` md5 variants across env copies must be reconciled first.
