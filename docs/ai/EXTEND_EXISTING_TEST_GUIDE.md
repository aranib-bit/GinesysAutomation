# Adding a check to an existing page, feature or test

[NEW_TEST_FROM_SCRATCH_GUIDE](NEW_TEST_FROM_SCRATCH_GUIDE.md) covers a brand-new test. This guide covers the other, more common case: the feature and its tests already exist and you must **add a cross-cutting check** (audit, Actual Results, UI validation, a new DB level, a new field) without breaking the tests that already pass. Worked case: *add the audit check to AP / AR voucher tests that do not have it*.
> Quality rules for any new/extended check (assert-backed steps, no swallowed exceptions, mutation check): [test-quality-guardrails.md](../conventions/test-quality-guardrails.md).


Companion guides: [AUDIT_CHECK_GUIDE](AUDIT_CHECK_GUIDE.md), [ACTUAL_RESULTS_GUIDE](ACTUAL_RESULTS_GUIDE.md), [UI_VALIDATION_STANDARDS](../ui/UI_VALIDATION_STANDARDS.md), [CHANGE_IMPACT_ANALYSIS](CHANGE_IMPACT_ANALYSIS.md), [no-duplication](../conventions/no-duplication.md).

## 1. Principles
1. **Modify, do not fork.** Never copy a test into a "with audit" twin. Add steps to the existing flow so every existing scenario inherits the check.
2. **Edit the layer that all scenarios share.** One change in a shared behaviour covers N scenarios; a change in a test class covers only that class (section 2).
3. **Additive and soft.** New steps are soft (`softStep`, `Kind.SNAPSHOT|DATABASE|UI`), placed in the documented node order, with new stable step names. Existing step names, order and hard assertions do not change (step names are a report contract).
4. **Selection must not change.** Adding `features = AppFeature.AUDIT` to a `@FrameworkAnnotation` only makes the test *also* selectable by `-Dfw.feature=AUDIT`; with no `fw.*` filter the interceptor returns everything, so default suites are unaffected (`TODO(verify)` the exact filter semantics in `AnnotationMethodInterceptor` before relying on it for a feature-filtered profile).
5. **A new check may expose a real defect.** A previously green scenario may turn red because the new assertion is the first to look. Do not loosen the check to restore green: classify it (section 5).
6. **Verify with the smallest run**, then re-run only failed scenarios; no follow-up full-suite run.

## 2. Find where the change goes
| Test style | Where the steps live | Edit |
|---|---|---|
| **Scenario-enum + predicate** (GV Create, AR Create, AP Create) | `*PredicateFactory` behaviours (e.g. `GeneralVoucherPredicateFactory.POSITIVE_CREATE_BEHAVIOR`, `ArVoucherPredicateFactory`, `ApVoucherPredicateFactory`) | **one edit in the behaviour** covers every scenario that uses it |
| **Inline steps in the test class** (Edit/Delete/Revert: `EditApVoucher`, `EditArVoucher`, `DeleteApVoucher`, `DeleteArVoucher`, `RevertApVoucher`, GV equivalents) | the test method's own `StepExecutor.step(...)` sequence | edit each class, but **move the repeated block into one shared flow step** instead of pasting it into five classes (proposed home: a new `VoucherAuditFlowSteps` next to `VoucherSaveFlowSteps` in `com.gsl.flow.Finance.Operations.Common`; does not exist yet) |
| **API tests** (`ApVoucherApiTest`, `ArVoucherCreateApiTest`, `GeneralVoucherApiTest`, `ApVoucherLifecycleApiTest`) | the test or `*DataSetup` | add the API-side check (`AuditApiReader` + checks class) and keep the UI and API runs consistent (`ActualResultsHolder.setApiRun(true)`) |
| **Shared validator/DAO/page object** | `validation.db.*`, `database.dao`, page/components | high fan-in: do the impact analysis first ([CHANGE_IMPACT_ANALYSIS](CHANGE_IMPACT_ANALYSIS.md)) |

## 3. Current state of the audit check (verified by grep, 2026-11-23; re-check before you start)
| Test | Snapshot / aud2 pass | `Audit State` + Actual Results audit line | API audit | `AppFeature.AUDIT` |
|---|---|---|---|---|
| GV Create / Edit / Delete / Revert | yes | yes | yes | Create (`FIN-GV-ADD-MIXED`), Edit, Delete, Revert |
| AP Edit / Delete / Revert (UI) | yes (`APVoucher{Edit,Delete,Revert}ChangeSets`; step named `Database Validation`) | not found | not found | no |
| AR Edit | yes (`ARVoucherEditChangeSets`, step `Database Snapshot Validation`) | not found | not found | no |
| AR Delete | step `Database Validation — Audit Trail` present | not found | not found | no |
| AP / AR **Create** (UI) | **none** (no create change sets, no snapshot, no audit state) | no | no | no |
| AP lifecycle API (Revert/Delete) | uses `SnapshotService` + AP change sets | no | no | no |
| Masters (Vendor/sub-ledger, 2026-11-24) | yes: `SubLedgerCreateChangeSets` + soft `Database Snapshot Validation`, and a Level 4 `aud2_finsl` check in `SubLedgerDbValidator` | `Audit State — Before Save` recorded to `SubLedgerActualResultsHolder` | not found | not found |
So "adding audit to AP/AR" means different work per row: **Create** needs the whole chain; **Edit/Delete/Revert** already run the aud2 pass through the snapshot validator and mainly need the Audit State line, the API audit path and the tag. `TODO(verify)` each cell against the code of the test you touch.

## 4. Recipe: retrofit the audit check (AP / AR Create as the example)
1. **Baseline first.** Run the smallest existing scenario unchanged (`-P<profile> -Denv=clone-staging -Drunmode=local` with the `*.group`/`fw.*` filter) and keep its report: you need it to tell what *you* changed from what was already failing.
2. **Impact analysis** ([CHANGE_IMPACT_ANALYSIS](CHANGE_IMPACT_ANALYSIS.md)): which behaviours/tests/profiles/suites run this flow (`TestSelectionEngine`, `-D<x>.group`, `CoverageCatalog`), which data sources (Excel/DB/API) feed it, whether the API twin must change too.
3. **Declare the expected change.** Add `APVoucherCreateChangeSets` / `ARVoucherCreateChangeSets` in `com.gsl.validation.snapshot.finance` modelled on `GeneralVoucherCreateChangeSets.build(ctx, data)` (new classes; `VoucherEditChangeSets` shows the shared-helper pattern). The persistence map already includes the voucher tables and their `aud2_*` pairs for every `VoucherDomain`, so no registration is needed (new table: [AUDIT_CHECK_GUIDE](AUDIT_CHECK_GUIDE.md) case C).
4. **Insert the steps at the documented positions** of the existing flow (do not reorder existing steps):
   - inside the last fill step: `AuditStateSummary.resolveFor(VoucherPersistenceMapFactory.build(VoucherDomain.AP))` -> `StepSummaryBuffer.record(...)` -> `ActualResultsHolder.get().setAuditState(...)`;
   - after `Close Voucher Page` / `Logout (deferred)` and next to the existing validation steps: `softStep(ctx, "Database Snapshot Validation", Kind.SNAPSHOT, ...)` with an empty BEFORE, AFTER via `SnapshotService(new Aud2SnapshotDao())`, `VoucherSnapshotValidator`, one `assertAll()`; for `db.available=no`, `softStep(ctx, "API Audit Validation", ...)` with `AuditApiReader`;
   - keep `finalizeAsserts(ctx)` last. If the flow predates `softStep` (inline test classes), wrap the new step in the same soft mechanism the file already uses; do not introduce a hard assert.
5. **Reporting.** `ActualResultsLogger.buildAuditStateSummaryLine` is GV-specific (four hard-coded tables); extend it by domain rather than copying it ([ACTUAL_RESULTS_GUIDE](ACTUAL_RESULTS_GUIDE.md)). Add the `aud2_* <action> row expected` note to the domain's Expected Results logger (`ApVoucherExtentDescriptionLogger` etc.; the GV one hard-codes `VoucherDomain.GV`).
6. **Tag** the method: add `features = AppFeature.AUDIT` to its existing `@FrameworkAnnotation` (keep every other attribute).
7. **Switches.** The new steps must honour `ValidationSwitches.run(Area.DB)` / `run(Area.API)`, `ValidationSwitches.auditEnabled()` (API audit step) and `db.available`; check that the `-Dfw.feature=AUDIT` audit-only run (`skipNonAudit()`) still behaves.
8. **Compile, unit-test the new change set** (there are no unit tests for `DiffEngine` etc.; add one for new change-set logic), **dry-run selection** (`-Dfw.selection.dryRun=true`) to prove the same invocations are selected as before, then run the smallest scenario.
9. **Compare with the baseline report**: same node order, only the new nodes added, no existing node renamed.
10. **Docs:** module doc (`docs/modules/finance/AP_VOUCHER.md` etc.), `AUTOMATION_COVERAGE_MATRIX`, the audit table in section 3 of this guide, `DECISION_LOG` if a convention changed.

## 5. When the new check turns a green test red
- **First prove it is real:** read the "Audit Trail" table and `logs/db-validation.log` (`AUDIT-*` tags). Common false causes: the table is not audit-active or its trigger is disabled (informational by design), the column is excluded (`aud2_active_tab_col`), the `AuditFk` entry is missing (0 rows, warning), a too-short `audit.api.wait.seconds`.
- **Genuine application defect:** record it as `ColumnRule.knownIssue(...)` / `KNOWN_ISSUE` with a note, so the report is honest and the test stays actionable. Never raise a timeout or weaken the rule to turn it green; never delete the check.
- **Wrong expectation:** fix the `ExpectedChangeSet`, with the live DB/API evidence in a code comment.
- Re-run **only the affected scenarios**.

## 6. Same approach for the other retrofits
| Retrofit | Change goes in | Do not |
|---|---|---|
| **Actual Results** field/section | holder field + `build<Section>` + `isCompletelyUntouched` ([ACTUAL_RESULTS_GUIDE](ACTUAL_RESULTS_GUIDE.md)); deposit in the existing validator before its assertion | change existing section order/labels; deposit after the assert |
| **UI validation** for a page that lacks it | `VoucherUiSpec` subclass + `uiStage()` + baseline rows + `Capture blank-form UI state` / soft `UI Validation` steps ([UI_VALIDATION_STANDARDS](../ui/UI_VALIDATION_STANDARDS.md)) | write a parallel validator; hard-assert; skip baseline rows (use visible SKIP) |
| **New DB level / table check** | the leveled validator (`validation.db.<module>`), new `Level N` banner | change earlier levels' pass/fail semantics |
| **Names in brackets / a new coded value in DB validation** | the renderer/validator resolves the name via an existing DAO or enum, fail-soft ([DATABASE_GUIDELINES](../data/DATABASE_GUIDELINES.md) 8.1a) | hard-code names or take them from Excel |
| **creation_dt save-time check on a flow that lacks it** | pass `saveStartTime` stamped in `clickSave`'s `beforeSave` to the validator; tolerance from `db.creation.tolerance` (8.1b) | add a literal tolerance, or raise it to turn a red test green |
| **Missing data mode on an existing supplier** (e.g. Vendor API) | implement the missing `TestDataSource` for that mode with an explicit `case`; no `default`; same DTO and `TestCaseId`s ([NEW_TEST_FROM_SCRATCH_GUIDE](NEW_TEST_FROM_SCRATCH_GUIDE.md) Step 6c) | fall back to Excel, fabricate references, or catch the `UnsupportedOperationException` to continue |
| **New tab/section/field on a tabbed master form** | the section class + layout/field enum per [PAGE_COMPONENT_OBJECT_GUIDE](../ui/PAGE_COMPONENT_OBJECT_GUIDE.md), wired into the fill flow in the same change | add a per-master copy of a tab, or a field to a shared mixed-bag class |
| **Application added/renamed/removed a dropdown option** (drift notice) | update the contract enum (exact label, order), grep `pages/**`, `flow/**`, fixtures and Excel enum keys, rerun the affected scenarios and the option-set check ([DROPDOWN_OPTION_CONTRACT_GUIDE](../ui/DROPDOWN_OPTION_CONTRACT_GUIDE.md) 4.6) | silence it by loosening the comparison, or add the value as a `String` |
| **New field on an existing page** | enum label + `Loc` locator + page method + data (DTO/Excel column with optional-column handling, e.g. `OptionalColumnMerger`) + deposit/assert | break existing Excel workbooks in other `env/*` copies (new columns must be optional) |
| **New scenario on an existing feature** | scenario enum constant + `SHOULD_RUN` case + `CoverageCatalog` row + `*ExecutionGroup` tier ([NEW_TEST_FROM_SCRATCH_GUIDE](NEW_TEST_FROM_SCRATCH_GUIDE.md) Step 6) | rely on `default -> true`/`false` in `SHOULD_RUN` |

## 7. Pull-request checklist for a modification
- [ ] Baseline run of the smallest existing scenario captured before the change.
- [ ] Change made in the shared layer where one exists; repeated inline blocks extracted, not pasted.
- [ ] New steps soft, named uniquely, placed per the node order; no existing step renamed/reordered; `finalizeAsserts` still last.
- [ ] Selection unchanged (dry-run lists the same invocations; only an additive `features` tag).
- [ ] Both run modes considered: UI and API twin; `db.available=no`; each `testdata.source`.
- [ ] Switches honoured (`ValidationSwitches`, `auditEnabled()`); audit-only run still works.
- [ ] New failures triaged per section 5; nothing loosened to get green.
- [ ] Only the affected scenarios re-run (no follow-up full run); results reported honestly, including what was not run.
- [ ] Docs updated: module doc, coverage matrix, section 3 table, checklists if a convention changed.

## Source of Truth
`com.gsl.flow.Finance.Operations.Common.VoucherSaveFlowSteps`, `GeneralVoucherPredicateFactory`, `EditApVoucher`, `EditArVoucher`, `DeleteApVoucher`, `DeleteArVoucher`, `RevertApVoucher`, `ApVoucherLifecycleApiTest`, `com.gsl.validation.snapshot.finance.*ChangeSets`, `AnnotationMethodInterceptor`, `ValidationSwitches` (grep of snapshot/audit usage in `com.tests.Finance.Operations.Vouchers`, 2026-11-23).

## Status
Partially Verified: the state table (section 3) comes from a grep for `SnapshotService`, `AuditStateSummary`, `AuditApiReader`, `AppFeature.AUDIT` and step names; the recipe is a design built on those classes. `VoucherAuditFlowSteps`, `APVoucherCreateChangeSets` and `ARVoucherCreateChangeSets` are **proposed**, not existing. Nothing was run.

## Last Reviewed
2026-11-23

## Known Gaps
`TODO(verify)`: `AnnotationMethodInterceptor` behaviour when `-Dfw.feature` is set and a test has no `features`; whether AP Edit/Delete/Revert record an audit-state line under another helper; the exact Expected Results logger per domain for the audit note.
