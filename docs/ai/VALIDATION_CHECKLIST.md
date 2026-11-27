# Validation Checklist

Never claim a test passed unless it was executed. State "compiled, not run live" when that is the truth.

## 1. Build
- [ ] `.\mvnw.cmd -q compile` (or IntelliJ Maven + JDK 17) succeeds. `mvn`/`JAVA_HOME` are not on PATH.

## 2. Run the smallest relevant test first
| Goal | Command (verify locally) |
|---|---|
| One unit test class | `.\mvnw.cmd test -Dtest=ClassName -Denv=clone-staging -Dsurefire.failIfNoSpecifiedTests=false` |
| One profile | `.\mvnw.cmd clean test -P<profile> -Denv=clone-staging -Drunmode=local` |
| Filter by metadata | add `-Dfw.module=FINANCE -Dfw.subModule=FinanceGenVoucher -Dfw.operation=ADD -Dfw.selection.dryRun=true` to preview selection |
| API tests | `-Pgv-api` / `-Par-api`, with `-Dtestdata.source=API -Dfw.type=API` |

Notes: a plain `mvn test` runs `testng.xml` (profiles set `suiteXmlFiles`); `-Dtest` precedence over `suiteXmlFiles` is relied on by existing docs but not verified (TODO(verify)). Launch long runs outside the agent's process tree.

## 3. What to verify
- [ ] UI defaults: the blank-form selected value equals the enum's UI default (`DEFAULT_CHANGED` rows triaged); in the "defaults saved" scenario the untouched dropdown's saved DB code equals the default's `dbCode()`.
- [ ] Short DB codes: each enum-coded column's saved value equals the enum's `dbCode()` (shown with its label in brackets); an unknown saved code (`UNKNOWN_DB_CODE`) was triaged.
- [ ] Option contracts: each fixed dropdown's live option list was compared with its enum (exact set, both directions); any `NEW_IN_APP` / `MISSING_IN_APP` row was triaged (enum updated, or a `UiKnownIssue` with a defect id), none left unexplained; helper not yet available => stated as not verified.
- [ ] Native UI verified: grep of `pages/**`/`flow/**` shows no new `Ext.ComponentQuery|setExtJsCombo|setGridCellValue|startEdit|WindowManager`; the action trail shows real clicks/typing; tab and combo read-backs are asserted.
- [ ] Each data mode was exercised: `-Dtestdata.source=EXCEL`, `DB` and `API` each selected the expected invocations (dry-run) and ran once, or the report names the mode **not run live**; no mode ended in `UnsupportedOperationException` or in another mode's data.
- [ ] Target test executed and result read from `reports/runs/<runId>/index.html` and `target/surefire-reports`.
- [ ] UI validation done where applicable (`validation.ui.enabled=yes`); for a new screen/test see section 3a.
- [ ] API validation done where applicable (`validation.api.enabled`, level `BLOCKING`/`STAGED`/`REPORT_ONLY`).
- [ ] DB / snapshot validation done where applicable (`db.available=yes`, `validation.db.enabled=yes`); on `qaprod` (no DB) the `validation.nodb.mode` fallback is understood.
- [ ] Negative scenarios checked if relevant.
- [ ] Data claims/reservations released; no stuck `UserPool` users (look for starvation warnings in logs).
- [ ] Parallel impact considered (thread-safety of new static state).
- [ ] Logs reviewed: `logs.zip` (`business.log`, `ui-actions.log`, `db-validation.log`, `diagnostics.log`, `framework.log`, `trace.log`).
- [ ] Failures diagnosed via `RootCauseClassifier` category in the report, not by raising timeouts.

### 3a. Scenario / DB-layer / report checks (create, edit, delete flows)
- [ ] Every new scenario constant is listed in a `case` of `SHOULD_RUN` (`*FixtureFactory`, e.g. `ArVoucherFixtureFactory`), not left to a `default` branch (`default -> true` exists only in `ArVoucherFixtureFactory`; AP, GV and `VendorFixtureFactory` use `default -> false`, which silently drops an unlisted scenario).
- [ ] Scenario has a `CoverageCatalog` row (`com.gsl.utils.dataprovider.fixture.finance.CoverageCatalog`) and an `*ExecutionGroup` tier (e.g. `ArVoucherExecutionGroup`); `CoverageCatalogTest` still passes.
- [ ] DB validation is leveled (header, then detail/child tables) and uses soft assertions (hard assert only for row existence); results go through `DatabaseLogger` and `ActualResultsHolder`.
- [ ] `VoucherSaveFlowSteps.finalizeAsserts(ctx)` is called after the soft steps (`softStep` with `CombinedValidationError.Kind`) so deferred failures surface as one `CombinedValidationError`.
- [ ] Both switch layers are honoured: `validation.<ui|api|db>.enabled` (run) and `report.validation.<ui|api|db>.enabled` (report detail) via `ValidationSwitches.run(Area)` / `mode(Area)`; `db.available=no` follows `validation.nodb.mode=API|SKIP`.
- [ ] Report node tree order and `StepExecutor` step names are stable (Login, Test Data Gathering/Resolution, Open list/form, per-tab fills, Save, Post-Save, Verify, validation steps, Finalize).
- [ ] Test Data Resolution node, Expected Results (`*ExtentDescriptionLogger`) and Actual Results (`ActualResultsHolder`) are present in the report.
- [ ] Codes show their names in brackets (owner site, GL, OU, payment mode); the `creation_dt` row/line shows `saved at HH:mm:ss (within Ns)` and the real delay against the configured `db.creation.tolerance`; if the delay is large, the Save-to-commit path (popups) was diagnosed rather than the tolerance raised.
- [ ] In the `Database Validation` step every level shows its banner, SQL block, table and a green summary box with ✓/✗ per check (a failing check shows ✗ and the level's `DatabaseLogger.checkFailed` block); no level is missing a summary.
- [ ] Actual Results node appears after `Test Result` on a passing run **and** a forced failing run; values spot-checked against the DB/UI/API; unreached steps show SKIP; no data leaks into the next test on the same thread; `report.validation.*.enabled` honoured ([ACTUAL_RESULTS_GUIDE](ACTUAL_RESULTS_GUIDE.md) section 6).
- [ ] Audit check ([AUDIT_CHECK_GUIDE](AUDIT_CHECK_GUIDE.md) section 7): "Audit Trail" table (or an explicit SKIPPED row with the reason) for every audit-active table in `Database Snapshot Validation`; `Audit State` line/table present; with `db.available=no` `API Audit Validation` ran (or the report says `validation.nodb.mode=SKIP`); `-Dfw.feature=AUDIT` selects the test; `logs/db-validation.log` has no `AUDIT-ERROR` or "0 rows" degradation warning for the new tables; a trigger-disabled table is informational, not a failure.
- [ ] Title sentence is built: the DTO is recognised by `FinanceDomainReporter.supports` and a description builder exists (`*DescriptionBuilder`), giving `[<TestCaseId>-NN] ... [i/n]`.
- [ ] Sub-ledger/master classes (`SubLedgerScenarioType`, `SubLedgerPredicateFactory`, `SubLedgerDbValidator`) are present on disk, uncommitted, not yet reviewed and have not been run live; `finsl` child-table columns stay `TODO(verify)` until confirmed on the live DB (`../modules/master/SUBLEDGER_REVIEW_AND_REVISED_PLAN.md`). Also check that `SubLedgerPredicateFactory.negativeFormValidationBehavior()` calls `finalizeAsserts` (it did not when read on 2026-11-20).
- [ ] UI validation (every new screen/test, voucher or master): a spec exists (`VoucherUiSpec` subclass; `SubLedgerUiSpec` for masters, on disk as of 2026-11-24); baseline rows exist in `Finance/UiStyleBaseline.xlsx` for it, or the missing ones show as visible SKIP with the observed value; the stage is wired in flow order (`Capture blank-form UI state` after `Open Add Form`, per-tab/section capture around the fills, soft `UI Validation` before `Click Save`); `UiSoftAssertGuardTest` passes and covers any new stage class (it scans `src/main/java/com/gsl`; extend it if the new stage renders or asserts itself); GV/AR/AP UI results are unchanged (`UiValidationStandardsTest` green, same counts in a re-run of only the affected scenarios).

### 3b. Can this test fail? (required for every new test)
- [ ] Mutation check: break the path once (wrong expected message, already-existing ID, blank mandatory field, wrong DB value) and the test FAILS at the right step; evidence (report link/log) recorded. A test never seen failing is "compiled, not proven".
- [ ] No step logs PASS without an assertion behind it; no PASS inside a `catch`; no constant `return true`; no `*Verified(true)` flag set for a check that did not run.
- [ ] Negative scenarios: expected message asserted (not just "a popup appeared") and no persisted row (or the pre-existing row only, for duplicates).
- [ ] Save outcome observed (window closed/list row/success message); an error popup fails the test with its text.
- [ ] Each scenario's report shows its scenario-specific values being entered (PAN No, TDS section, etc.) — a scenario whose steps are identical to another is a duplicate.
- [ ] DB comparisons use expected-from-data; null in DB where data had a value is a failure.
- [ ] In Excel mode, only rows meant for the test method run under it (check invocation count per method).
- [ ] Schema change (new/renamed DB column): every validator touching the table was found by grep and updated, and a changed value in the new column is detected ([DATABASE_GUIDELINES](../data/DATABASE_GUIDELINES.md) 8.4a).
- [ ] Remediation or "fixed" status in a review/findings doc maps each item to code + test + run id; scenarios, data modes (Excel/DB/API) and environments not run are listed as unverified ([test-quality-guardrails](../conventions/test-quality-guardrails.md) G21).
- [ ] Negative scenarios assert the exact enum message (G22).
- [ ] Data shortage shows as Skip with a reason (`IllegalStateException`), other loader exceptions show as failures.
See [test-quality-guardrails.md](../conventions/test-quality-guardrails.md).

## 4. Fix verification rule
Re-run **only the failed scenarios** (e.g. with `api.rows` / `gv.onlyIndexes` / `-Dfw.*` filters or a narrow suite). Do not follow with a full-suite run.

## 5. Regression
- [ ] Regression scope chosen from `CHANGE_IMPACT_ANALYSIS.md` section 6, or consciously skipped with reason.

## 6. Reporting honesty
- [ ] Report distinguishes: executed and passed / executed and failed / compiled only / not run.
- [ ] Items depending on live environment access are listed as unverified.

## Source of Truth
`pom.xml` profiles, `AnnotationMethodInterceptor`, `TestSelectionEngine`, `../execution/TEST_EXECUTION_GUIDE.md`.

## Status
Partially Verified (commands taken from existing docs/pom; not executed here).

## Last Reviewed
2026-11-20

## Known Gaps
`-Dtest` vs `suiteXmlFiles` precedence unverified. Section 3a is new (2026-11-19) and not yet exercised on a master (sub-ledger) test; master UI validation classes now exist but have not been run live, and the master `Database Validation` still lacks per-level summary boxes (see DATABASE_GUIDELINES 8.1c). `api.rows` / `*.onlyIndexes` semantics only skimmed.
