# Audit check: how to add it for a new test case

The ERP writes an audit trail (`aud2_*` tables, and the AuditLog API) every time a voucher is created, edited, reverted or deleted. The framework checks that trail as part of the test. This guide explains what is checked, which switches control it, where it sits in a test, and the recipe for adding it to a new test, a new voucher type, a new table, or a sub-ledger master (generalised engine, case D).
> Quality rules for any new/extended check (assert-backed steps, no swallowed exceptions, mutation check): [test-quality-guardrails.md](../conventions/test-quality-guardrails.md).


**Adding audit to an existing feature or test** (e.g. AP/AR Create, or the Audit State line for AP/AR Edit): follow [EXTEND_EXISTING_TEST_GUIDE](EXTEND_EXISTING_TEST_GUIDE.md) (current state table, where to insert, how to handle new failures). Related: [NEW_TEST_FROM_SCRATCH_GUIDE](NEW_TEST_FROM_SCRATCH_GUIDE.md) Step 7, [ACTUAL_RESULTS_GUIDE](ACTUAL_RESULTS_GUIDE.md), [DATABASE_GUIDELINES](../data/DATABASE_GUIDELINES.md), [API_VALIDATION_STANDARDS](../api/API_VALIDATION_STANDARDS.md), [LOGGING_AND_REPORTING](../execution/LOGGING_AND_REPORTING.md).

## 1. What "audit check" means here
| Piece | Where | What it asserts |
|---|---|---|
| **DB audit pass** (inside "Database Snapshot Validation") | `com.gsl.validation.snapshot` (`DiffEngine` pass 2) | after a change, the paired `aud2_X` table got the expected new audit row(s); field-level audit rows match the change |
| **API audit** ("API Audit Validation") | `AuditApiReader`, `AuditLogApiClient`, `GeneralVoucherApiAuditChecks` | the AuditLog API shows the new version for the voucher (used when there is no DB, `db.available=no`) |
| **Audit State** line | `AuditStateSummary` | which tables are audit-active and whether their trigger is disabled, shown before Save and in Actual Results |
| Delete audit trail | `AuditAssertion.assertAuditDeleted` | a delete left the expected audit row |

It is **not** the business-data check (`Database Validation` Levels 1-4) and not the UI contract (`UI Validation`). The snapshot engine does both the data diff and the audit pass in one call; they cannot be separated.

## 2. Switches (verified)
| Switch | Effect |
|---|---|
| `validation.audit.enabled` (`FrameworkConfig`, default `yes`, **not in any properties file**, only an `@DefaultValue`) | gates the API "API Audit Validation" steps (Create/Edit/Delete/Revert) and Delete's "Database Validation — Audit Trail". Read through `ValidationSwitches.auditEnabled()` |
| `audit.api.wait.seconds` (default `15`, also only a default) | how long `AuditApiReader.awaitNewVersion` polls (every 1 s) for the new audit version; on timeout it logs a warning and returns the last capture, never throws |
| `validation.db.enabled` + `db.available` | control the aud2 pass **inside** "Database Snapshot Validation". **`validation.audit.enabled=no` does not turn that pass off** (the Javadoc of `ValidationSwitches` says it cannot be separated) |
| `validation.api.enabled` | required together with `auditEnabled()` for the API audit step |
| `-Dfw.feature=AUDIT` | **audit-only run**: `ValidationSwitches.auditOnly()` is true only when AUDIT is the *only* feature requested; then UI validation is forced off (`mode(Area.UI)`) and `skipNonAudit()` logs a skip for non-audit steps (`if (ValidationSwitches.skipNonAudit()) return;`) |
| `db.available=no` | aud2 tables are never queried. `validation.nodb.mode=API` (default) runs "API Validation" + "API Audit Validation" through `NoDbApiSession`; `SKIP` logs a skip and no audit step runs |

`ValidationSwitches.Area` is `{UI, API, DB}`: there is **no `Area.AUDIT` and no `report.validation.audit.*` key**; audit rows appear under the API/DB sections and follow those report modes. Select audit tests with `-Dfw.feature=AUDIT` (`AppFeature.AUDIT`; enum `APPROVAL, AUDIT, LIST_VIEW, ROLE, PROFILE`). Only four GV tests carry it today (`FIN-GV-ADD-MIXED`, Edit, Delete, Revert); no AP, AR or master test does.

## 3. Which case are you in?
```mermaid
flowchart TD
    A[New test needs audit check] --> B{Voucher test of an existing domain GV/AP/AR?}
    B -- yes --> C[Case A: new ChangeSet + flow steps]
    B -- no, new voucher type --> D[Case B: new VoucherDomain + ChangeSets]
    B -- no --> E{New table with an aud2 shadow?}
    E -- yes --> F[Case C: TableRule + auditTable + AuditFk]
    E -- no, a master e.g. Vendor / Sub-Ledger --> G[Case D: not available - proposed design]
```

### Case A - new scenario of GV / AP / AR
1. `VoucherPersistenceMapFactory.build(VoucherDomain)` already registers the voucher tables and their `aud2_*` pairs (`finvchmain`, `finvchdet`, `finpost`, `fincosttag`); nothing to register.
2. **Declare what must change** with `ExpectedChangeSet.builder(name)`: `rule(table, ColumnRule)`, `rule(table, rowKeyContains, ColumnRule)`, `expectRowInsert(table, predicate)`, `expectRowDelete(...)`, `mergeFrom(other)`, `build()`. Precedence is row-scoped override, then table-wide override, then the table's `TableRule` column rule, then its `defaultRule`. Reuse the existing builders: `GeneralVoucherCreateChangeSets.build(ctx, data)`, `GeneralVoucherEditChangeSets` (`headerEdit`, `paymentInfoEdit`, `detailLineEdit`, `detailLineGlTransition`, `addNewDetailLine`), `GeneralVoucherDeleteChangeSets.delete(ctx)`, `GeneralVoucherRevertChangeSets.revert(ctx, before, newStatus)`, shared `VoucherEditChangeSets`, and the AP/AR variants (`APVoucherEditChangeSets`, `APVoucherDeleteChangeSets`, `APVoucherRevertChangeSets`, `ARVoucherEditChangeSets`). Add a method, do not copy a class.
3. **Wire the flow in the standard order** (section 4).
4. Add the Expected Results note (`GeneralVoucherExtentDescriptionLogger.buildAuditExpectationNote` writes `aud2_* <action> row expected for: ...`; it is hard-wired to `VoucherDomain.GV`, see Known Gaps).
5. Tag the test method `@FrameworkAnnotation(..., features = AppFeature.AUDIT)` if it should be selectable with `-Dfw.feature=AUDIT`.

### Case B - a new voucher type (new `VoucherDomain` constant)
1. Add the constant and set its voucher type (`getVoucherType()`).
2. The default persistence map already includes the four tables and their aud2 pairs. If the domain has extra tables, override `VoucherDomain.additionalPersistenceTables()` (returns `List<TableRule>`, empty today) or `overridePersistenceTableRule(String)` (returns `Optional<TableRule>`, empty today).
3. Create `<Domain>CreateChangeSets`, `...EditChangeSets`, `...DeleteChangeSets`, `...RevertChangeSets` in `com.gsl.validation.snapshot.finance`, modelled on the AP/AR ones.
4. For `db.available=no`, add pure API audit checks like `GeneralVoucherApiAuditChecks` (methods `created`, `edited`, `reverted`, `deleted` over `AuditApiReader.Capture`; result groups `Audit · State`, `Audit · Voucher Header (FINVCHMAIN)`, `Audit · Voucher Detail (FINVCHDET)`, `Audit · Site Allocation (FINCOSTTAG)`). `AuditLogApiClient` wires only the two voucher modules `FinVoucher` and `Finance Site Allocation`.

### Case C - a new table that has an aud2 shadow
1. Add a `TableRule` for the data table (business/identity key, FK column(s), `participationCondition`, `defaultRule`, column rules) and `auditTable("aud2_<t>", rule)` to the map. `auditTable` pairs them: the audit rule participates only when the base table is audit-active **and** the data rule participates; its default is `ChangeExpectation.INSERT`.
2. Add the table to the **`Aud2SnapshotDao.AuditFk` allowlist**, which maps `AUD2_FINVCHMAIN` and `AUD2_FINVCHDET` to `vchcode`, `AUD2_FINPOST` and `AUD2_FINCOSTTAG` to `entcode`. An unknown table throws `IllegalArgumentException` from the DAO, **but `SnapshotService` turns any exception into 0 rows plus a warning**, so a missing entry silently removes audit coverage: check `logs/db-validation.log` for the warning.
3. Confirm the table appears in `aud2_active_table`; `Aud2AuditStateResolver.resolveAuditActiveTables` silently returns "not active" on a miss or a query error and the audit pass is then skipped.
4. `aud2_finchqdet` / `aud2_finchqmain` are deliberately **not** registered (audit registration unconfirmed, comment in `VoucherPersistenceMapFactory`).

### Case C2 - a new column on an already-audited table
The snapshot pass captures it automatically (`SELECT *`) and, if the table default is `MUST_NOT_CHANGE`, a changed value fails until you classify it (`ColumnRule.mustChangeTo` / `ignore` / `knownIssue` in the `*ChangeSets` or the table's `TableRule`). Whether an audit row is required for a change that touches only that column comes from the DB registry `aud2_active_tab_col.exclude_update_of_column` (resolved live by `ExcludedAuditColumnsResolver`), not from the framework. Full procedure and checklist: [DATABASE_GUIDELINES 8.4a](../data/DATABASE_GUIDELINES.md).

### Case D - a master (Vendor, Sub-Ledger): implemented with voucher parity
Master entities (Vendor, Sub Ledger Others, Sub Ledger Employees, Customer) now have full voucher-parity snapshot & audit trail coverage:
1. `DocumentContext` is generalized to carry `slcode`, `slid`, and `SubLedgerDomain`.
2. `Aud2SnapshotDao.AuditFk` includes `AUD2_FINSL` mapping `aud2_finsl` to `DocumentContext::getSlcode`.
3. `SubLedgerPersistenceMapFactory` (`com.gsl.validation.snapshot.master`) defines `finsl` + `aud2_finsl` table rules.
4. `SubLedgerDocumentContextResolver` resolves the entity's `DocumentContext` alongside live `AuditStateSummary` (`aud2_active_table` confirmed active for `FINSL`, and trigger `t_finsl_aud2` confirmed enabled).
5. `SubLedgerCreateChangeSets` builds the `ExpectedChangeSet` declaring `finsl` row insert, mandatory columns, and user-supplied fields.
6. The flow in `SubLedgerPredicateFactory` executes:
   - Before save: `AuditStateSummary.resolveFor(SubLedgerPersistenceMapFactory.build(domain))` -> records `Audit State — Before Save` in step summary and sets `SubLedgerActualResultsHolder`.
   - After save: `Database Snapshot Validation` soft step runs `VoucherSnapshotValidator` using `DiffEngine` (Pass 1 data diff + Pass 2 `aud2_finsl` audit existence and fields).
   - `SubLedgerActualResultsLogger` renders the compact `Audit: finsl ✓ active` line in Actual Results.

## 4. Where the audit steps sit in the flow
Create (reference: `GeneralVoucherPredicateFactory`, `CreateGeneralVoucher`):
1. Inside the fill step: `AuditStateSummary.resolveFor(VoucherPersistenceMapFactory.build(VoucherDomain.GV))` (works before a document exists) -> `StepSummaryBuffer.record(auditState.toSummaryLine("Audit State — Before Save"))` -> `ActualResultsHolder.get().setAuditState(auditState)`.
2. `Click Save`, post-save dialogs, verify, close, deferred logout.
3. DB available: `softStep(ctx, "Database Snapshot Validation", Kind.SNAPSHOT, ...)` - empty BEFORE (`new VoucherSnapshot(Collections.emptyMap())`), AFTER = `new SnapshotService(new Aud2SnapshotDao()).capture(context)`, `ChangeSet = GeneralVoucherCreateChangeSets.build(context, data)`, `VoucherSnapshotValidator.validate(...)`, one `assertAll()`.
4. `db.available=no` + API mode: `softStep(ctx, "API Audit Validation", Kind.DATABASE, ...)`: `AuditApiReader.awaitNewVersion(docNo, vchcode, from, c -> !c.main().isEmpty() && !c.det().isEmpty())` -> `GeneralVoucherApiAuditChecks.created(data, capture)` -> `ApiValidationReporter.append(...)`.
5. `VoucherSaveFlowSteps.finalizeAsserts(ctx, ...)` throws one `CombinedValidationError` (`Kind` is `UI, DATABASE, SNAPSHOT, OTHER`).

Edit / Delete / Revert (references: `EditGeneralVoucher`, `DeleteGeneralVoucher`, `RevertGeneralVoucher`):
- `Resolve Document Context` (`VoucherDocumentContextResolver.resolve(voucherNo, VoucherDomain)`; logs `new AuditStateSummary(...).logTable("BEFORE Save — Audit State")`), `Capture BEFORE Snapshot` (or `AuditApiReader.captureBefore(voucherNo)` when no DB), the action, `Capture AFTER Snapshot`.
- `Database Snapshot Validation` (or `API Rootview Validation` when no DB; this is a rootview diff, `GeneralVoucherEditApiValidator`, not an audit check), then `API Audit Validation` (Edit: `edited(...)`, a plain `StepExecutor.step`, predicate `c.maxVersion() > before.capture().maxVersion()`; Revert: `reverted(...)`; Delete: `deleted(...)` with a predicate that also waits for the site-allocation version).
- Delete only: `Database Validation — Audit Trail` using `AuditAssertion.assertAuditDeleted(ctx, auditDao, finvchmainRule, beforeRow)`, then `Database Validation — Full Table Deletion`.
All soft steps feed `finalizeAsserts`; keep the step names stable (they are the report contract).

## 5. How the DB audit pass decides (so you can write correct expectations)
- `DiffEngine.diff(context, before, after, changeSet)` runs two passes: (1) data tables are column-diffed with `ColumnRuleEngine`; (2) each `aud2_X` table is paired to base table `X` (strip `aud2_`). A new audit row is **demanded only if pass 1 found a non-excluded change** (`AuditComparator.compare(...).expectedAnyChange()`); no change, no audit row required. Excluded columns come from `ExcludedAuditColumnsResolver` (`aud2_active_tab_col.exclude_update_of_column`, cached per JVM).
- If the paired data table did not participate: "SKIPPED — paired data table did not participate".
- If `DocumentContext.auditTriggerDisabledTables` contains the table (trigger physically disabled, `AuditTriggerStateResolver` checks `pg_trigger` for `t_<table>_aud2`): an informational `SKIPPED — audit trigger physically disabled`, **passed = true**, never a failure; business-data checks for that table still run.
- A column in the audit exclude-list is classified `AUDIT_CHANGE` by `ChangeClassifier` in the report; `AuditComparator` also reports an `[AUDIT CHAIN DRIFT]` finding.
- `ChangeExpectation` values: `MUST_CHANGE`, `SYSTEM_CHANGE`, `MUST_NOT_CHANGE`, `INSERT`, `DELETE`, `RECREATED`, `IGNORE`, `MANDATORY`. `ColumnRule` factories include `mustNotChange`, `mustChangeTo`, `mustChange`, `systemTimestamp(col, tol)`, `systemUser`, `systemChangeTo`, `mandatoryNotNull`, `mandatoryNull`, `mandatoryOneOf`, `mandatoryZero`, `knownIssue`, `ignore`.

## 6. Reading the result
- Report: `SnapshotValidationReporter.render(label, result)` fills the soft step `Database Snapshot Validation (<duration>)` with child **content nodes** (made by `ExtentLogger.infoHtmlOnChildNode`, not `StepExecutor`): `Validation Summary`, `Exceptions` (only on failure), `Known Issues` (if any), `Change Classification Summary`, **`Audit Trail`** (one row per audit table checked: row-count existence, paired data table outcome, trigger status), `Audit Trail — Field-Level Detail` (when field-level audit checks exist), `Full Validation Details`. See [LOGGING_AND_REPORTING](../execution/LOGGING_AND_REPORTING.md) section 3.1; API audit rows have groups starting `Audit ·` and render in Actual Results' "API Validation" section ([ACTUAL_RESULTS_GUIDE](ACTUAL_RESULTS_GUIDE.md)). The Audit State line (`✓ active` / `— not audited` / `(trigger disabled)`) shows in Actual Results "DB Validation" for Create (`ActualResultsHolder.auditState`, rendered by `ActualResultsLogger.buildAuditStateSummaryLine`); Edit/Delete/Revert show it through `logTable(...)`.
- Logs: `AuditLoggingAspect` (needs the aspectjweaver `-javaagent`) writes every `@AuditTrace` method to `logs/db-validation.log` with tags `AUDIT-ACTUAL`, `AUDIT-RECONCILE`, `AUDIT-VERDICT`, `AUDIT-EXPECTED`, `AUDIT-CHAIN-CHECK`, `AUDIT-SKIP`, `AUDIT-TRIGGER-STATE`, `AUDIT-EXCLUDE-RESOLVE`, `AUDIT-ASSERT`, `AUDIT-ERROR` (default `AUDIT-TRACE`). Annotate new audit helper methods with `@AuditTrace("label")`.

## 6a. The audit sections in detail (what each shows and how to read it)
All are child content nodes of `Database Snapshot Validation (<duration>)`, rendered by `SnapshotValidationReporter.render` from one `DiffResult(columnChecks, auditChecks, auditFieldChecks, failures)`. Shape adapts to the operation so no column is shown that cannot carry a value.

**1. `Audit Trail`** (only when `auditChecks` is non-empty; collapsed). Header line: `<n> audit table(s) checked, <p> passed`. One row per audit-active `aud2_<table>` that participated (`AuditTableCheckResult`):

| Column | Meaning |
|---|---|
| Audit Table | `aud2_finvchmain`, `aud2_finvchdet`, `aud2_finpost`, `aud2_fincosttag` |
| Rows Before / Rows After | audit rows for this document before and after the action (Create: before = 0) |
| Trigger | `ENABLED`, `DISABLED` or `UNKNOWN` (`AuditTriggerStateResolver`) |
| Expected | what the diff engine demanded (a new audit row if pass 1 found a non-excluded change; a `SKIPPED — ...` label when the paired data table did not participate or the trigger is disabled) |
| Result | `PASS`/`FAIL` badge; failing rows are red; a skipped (trigger-disabled) row counts as passed |

**2. `Audit Trail — Field-Level Detail`** (only when `auditFieldChecks` is non-empty; collapsed). Header line: `<n> audit field(s) checked, <p> passed`; its anchor is the link behind "Audit Fields Checked" in the Validation Summary. One row per `AuditFieldCheckResult(table, recordId, operation, column, expectedOld, expectedNew, actualOld, actualNew, passed)`. The table **changes shape** (`resolveAuditFieldShape`):

| Shape | When | Columns |
|---|---|---|
| ROW_LEVEL | every check is a row-level INSERT/DELETE (`column == null`; the usual Create/Delete) | Table, Row (Business Key), Operation, Status |
| INSERT_ONLY | all INSERT but some carry column data | Table, Row (Business Key), Column, Value (actual new, else expected), Status |
| DELETE_ONLY | all DELETE but some carry column data | same, Value = actual old, else expected |
| FULL | a genuine mix (Edit/Revert: UPDATE rows have Old and New) | Table, Row (Business Key), Operation, Column, Expected Old, Expected New, Actual Old, Actual New, Status |

**3. `Full Validation Details`** (always; collapsed). Header line: `Columns Checked: <all> | Columns Shown: <visible>` plus ` (<n> unchanged MUST_NOT_CHANGE column(s) suppressed)` when `report.snapshotValidation.suppressUnchanged.enabled` is on, and a **Download full validation data (.xlsx)** link when `report.export.fullValidationXlsx.enabled` is on (the xlsx holds every checked column, under `reports/runs/<runId>/snapshots/`). Grouped **one foldable sub-section per table** (`finvchmain`, `finvchdet`, ...), each header showing per-category counts (e.g. `3 Mandatory (not null), 5 From UI (user-supplied), 4 System-generated`) and a table PASS/FAIL badge. Row shape per table:
- all rows are INSERT/DELETE-type (Create or Delete; `MANDATORY`, `MUST_CHANGE`, `SYSTEM_CHANGE` overrides allowed): **collapsed** `Row (Business Key) | Column | Value | Detail | Classification | Result` (Value = what was written for Create, what existed for Delete);
- otherwise (Edit/Revert): full `Table | Row (Business Key) | Column | Expectation | Detail | Before | After | Classification | Result`.
- `Detail` is the friendly form of the expectation: `Mandatory (...)`, `From UI (user-supplied)` (`MUST_CHANGE`), `System-generated` (`SYSTEM_CHANGE`), `Unchanged (expected)`, `New row (Insert)`, `Removed row (Delete)`, `Ignored (not compared)`, `Recreated (delete + reinsert)`.
- `Classification` (`ChangeClassification`): `USER_CHANGE` (filled via UI), `SYSTEM_CHANGE` (timestamps, mandatory codes, ids), `CASCADE_CHANGE` (new rows as a side effect), `AUDIT_CHANGE` (columns excluded from audit comparison), `IGNORED`, `UNEXPECTED_CHANGE` (a real failure), `KNOWN_ISSUE` (tracked defect: amber row, `KNOWN_ISSUE` badge, does not fail the test).
- `Row (Business Key)`, `Before`, `After` and `Value` are enriched with names: `glcode=7 (Cash Main)`, `slcode` -> SL name, `ycode` -> fiscal year, site codes -> site name, `payment_mode H` -> `H (Cash)`.
- Failed rows are red, known-issue rows amber.

The three sections sit with the others in this fixed order: `Validation Summary` (Tables Checked, Columns Checked, Passed, Failed, Audit Fields Checked, Overall Result; the counts link to the sections), `Exceptions`, `Known Issues`, `Change Classification Summary` (a Classification / What it means / Passed / Failed row for every enum value, zero rows included), then the three above. Read order when triaging: Summary -> Exceptions -> Audit Trail (did the audit row appear?) -> Field-Level Detail (which column differed?) -> Full Validation Details (every checked column).

## 7. Done when
- [ ] All three audit sections are present as described in section 6a (`Audit Trail`, `Audit Trail — Field-Level Detail` when field checks exist, `Full Validation Details` with per-table sub-sections); none is shown empty or with an always-blank column.
- [ ] The test has an `Audit State — Before Save` line (Create) or `BEFORE ... — Audit State` table (Edit/Delete/Revert).
- [ ] `Database Snapshot Validation` shows an "Audit Trail" table for every audit-active table, or an explicit SKIPPED row with the reason; nothing silently missing.
- [ ] With `db.available=no`, `API Audit Validation` runs (and honours `audit.api.wait.seconds`); with `validation.nodb.mode=SKIP` the report says it was skipped.
- [ ] Soft steps only; `finalizeAsserts` is called; step names unchanged.
- [ ] Test tagged `AppFeature.AUDIT` if it should run with `-Dfw.feature=AUDIT`; an audit-only run (`-Dfw.feature=AUDIT`) selects it and skips non-audit steps.
- [ ] `logs/db-validation.log` has no `AUDIT-ERROR` and no `degraded to 0 rows` warning for your tables.
- [ ] `docs/ai/VALIDATION_CHECKLIST.md` audit item ticked; module doc and coverage matrix updated.

## 8. Anti-patterns
- Treating a trigger-disabled table as a failure (it is informational by design).
- Expecting an audit row when only audit-excluded columns changed (pass 1 finds nothing, so none is required).
- Adding a table to the persistence map but not to `AuditFk` (silent loss of coverage).
- Hard-asserting an audit step or running it outside `softStep`; skipping `finalizeAsserts`.
- Assuming `validation.audit.enabled=no` disables the DB audit pass (it does not).
- Polling with a fixed sleep instead of `AuditApiReader.awaitNewVersion`; raising `audit.api.wait.seconds` to mask a missing audit row (diagnose instead).
- Claiming audit coverage for a master or for AP/AR tests that carry no `AUDIT` tag.

## 9. Tests that guard it
`ValidationSwitchesUnitTest` (`auditOnly`, `auditEnabled`, UI-off-in-audit-only, mode resolution), `GeneralVoucherApiAuditChecksUnitTest` (7 tests), `ApiPojoStandardGuardTest` (caps untyped JSONPath in `AuditLogApiClient` at 3). **No unit tests exist** for `DiffEngine`, `VoucherPersistenceMapFactory`, `Aud2SnapshotDao`, `AuditComparator` or `AuditStateSummary`: they are covered only by live runs. Add a unit test with any new change-set or check logic.

## Source of Truth
`com.gsl.validation.ValidationSwitches`, `com.gsl.config.FrameworkConfig`, `com.gsl.validation.snapshot.{SnapshotService,DiffEngine,VoucherSnapshotValidator,SnapshotValidationReporter,ExpectedChangeSet,TableRule,ColumnRule}`, `...snapshot.finance.{VoucherPersistenceMapFactory,Aud2SnapshotDao,AuditStateSummary,VoucherDocumentContextResolver,GeneralVoucher*ChangeSets}`, `com.gsl.validation.api.{AuditApiReader,GeneralVoucherApiAuditChecks}`, `com.gsl.api.client.AuditLogApiClient`, `com.gsl.aspects.AuditLoggingAspect`, `GeneralVoucherPredicateFactory`, `EditGeneralVoucher`, `DeleteGeneralVoucher`, `RevertGeneralVoucher` (read 2026-11-23).

## Status
Cases A-C read from the code and not run live in this pass. Case D is a proposed design.

## Last Reviewed
2026-11-23

## Known Gaps
`TODO(verify)`: whether `aud2_active_table` marks the `finsl*` tables active; which AP/AR tests should carry `AppFeature.AUDIT`. Known code inconsistencies (recorded, not fixed): Delete's `Database Validation — Audit Trail` says `aud2_finvchmain` is not exposed through the API while a separate `API Audit Validation` step exists; Create skips "Database Validation" in audit-only runs but not the snapshot step; `ActualResultsLogger.buildAuditStateSummaryLine` (hard-coded four tables) and `GeneralVoucherExtentDescriptionLogger.buildAuditExpectationNote` (`VoucherDomain.GV`) are GV-specific; `validation.audit.enabled` / `audit.api.wait.seconds` are not declared in any properties file.
