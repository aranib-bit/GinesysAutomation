# TESTING

How tests are layered, selected, run, judged and reviewed in this repo. Commands are Windows PowerShell; `mvn`/`JAVA_HOME` are not on PATH, use `.\mvnw.cmd`. Details: [TEST_EXECUTION_GUIDE](execution/TEST_EXECUTION_GUIDE.md), [TESTNG_SUITE_GUIDE](execution/TESTNG_SUITE_GUIDE.md), [CONFIGURATION_AND_ENVIRONMENTS](execution/CONFIGURATION_AND_ENVIRONMENTS.md), [JENKINS_PIPELINE_GUIDE](execution/JENKINS_PIPELINE_GUIDE.md).

## 1. Layers
| Layer | Where | Needs browser/env? |
|---|---|---|
| **Offline unit/guard tests** | `src/test/java/com/tests/API` (`*UnitTest`, `*WireTest`), `config`, `Validation` *(counts: exploration 2026-11-25)* | no (some need `-Denv=clone-staging` to load config) |
| **UI / API integration tests** | `com.tests.Finance` (vouchers, setup), `Inventory`, `Procurement`, `SalesDistribution`; extend `WebTest` or `WebApiTest` | yes (environment, users, browser for UI) |
| Probes/mains | `ClaimProbeMain`, `*Probe` | not tests |

## 2. Guard tests (cheap, run often)
`ApiPojoStandardGuardTest` (api client rules; its baseline may only shrink), `UiSoftAssertGuardTest` (UI validation stays soft, DB validation still runs), `CoverageCatalogTest`/`CoverageWorkbookTest` (coverage catalogue and workbook), `ValidationSwitchesUnitTest` (incl. audit-only), `SubLedgerArchitectureUnitTest`, `WebApiTokenRedactionUnitTest`, `EnvConfigTest`, `DbAvailabilityConfigTest`, `UiValidationStandardsTest`. Run unit tests with `-Denv=clone-staging`:
```powershell
.\mvnw.cmd -o test -Denv=clone-staging -Dtest=ApiPojoStandardGuardTest,UiSoftAssertGuardTest -Dsurefire.failIfNoSpecifiedTests=false
```
`TODO(verify)`: that `-Dtest` overrides the pom's hard-wired `suiteXmlFiles` in surefire 3.2.5 (the docs rely on it). There is no unit test for `DiffEngine`, `VoucherPersistenceMapFactory`, `Aud2SnapshotDao`, `AuditComparator` or `AuditStateSummary`.

## 3. Selecting and running
- Profiles in `pom.xml` swap the suite file (about 40, e.g. `smoke`, `gv-mandatory`, `ar-mandatory`, `ap-mandatory`, `*-regression-phaseN`, `*-ui`, `ar-api`/`gv-api`, `cpd`); always pass `-Denv`:
```powershell
.\mvnw.cmd clean test -Pgv-mandatory -Denv=clone-staging -Drunmode=local
```
- `browser.properties` ships `runmode=remote`, so a local run needs `-Drunmode=local` (or `docker_grid` with `-Dheadless=true`).
- Tiers via system properties: `gv.group`, `gv.edit.group`, `arv.group`, `apv.group` = `MANDATORY` | `REGRESSION_PHASE1..3`. Filters through `AnnotationMethodInterceptor`/`TestSelectionEngine`: `-Dfw.module/.subModule/.group/.operation/.feature/.scope/.type`, `-Dexec.speed`, `-Dfw.selection.dryRun=true` (list without running). `-Dfw.feature=AUDIT` alone is an audit-only run. Row filters: `-Dapi.rows=<method>:<n>`, `-Dgv.onlyIndexes`, `-Darv.onlyIndexes`. API tests are excluded unless requested (`-Dfw.type=API`).
- TestNG `<groups>` are not used for selection; parallelism is per suite (see the suite guide); `@DataSupplier(runInParallel=true)` is incompatible with session reuse.
- Retry is off by default (`retry.max.count`, `ExecutionConfig`); a retry-passed row shows an amber Retry badge, never silently green.
- Launch long test JVMs from your own terminal, not inside an AI agent's process tree; verify a fix by re-running **only the failed scenarios**, then stop (no follow-up full run).

## 4. Data modes and switches
`testdata.source` = `EXCEL` | `DB` | `API`: **a new test must work in all three, with no fallback to Excel** ([NEW_TEST_FROM_SCRATCH_GUIDE](ai/NEW_TEST_FROM_SCRATCH_GUIDE.md) Step 6c; current gap: Vendor API mode). Data source, run mode and validation stay separate. Validation switches: `validation.ui|api|db.enabled`, `report.validation.*`, `db.available`, `validation.nodb.mode`, `validation.api.level`, `validation.audit.enabled` ([AUDIT_CHECK_GUIDE](ai/AUDIT_CHECK_GUIDE.md)). `qaprod` has no DB: DB-mode profiles fail fast there.

## 5. What a good test must show
Quality rules G1-G25 ([test-quality-guardrails](conventions/test-quality-guardrails.md)): a PASS needs an assertion, a test must be able to fail (do a mutation check before calling it done), negatives assert message and no side effect, every DTO field is consumed. Every create/edit/delete test also has: UI validation node, per-level DB validation boxes, names in brackets, the `creation_dt` check with `db.creation.tolerance`, audit check (voucher and sub-ledger masters), Actual Results on pass and fail ([ACTUAL_RESULTS_GUIDE](ai/ACTUAL_RESULTS_GUIDE.md)). Checklists: [IMPLEMENTATION_CHECKLIST](ai/IMPLEMENTATION_CHECKLIST.md), [VALIDATION_CHECKLIST](ai/VALIDATION_CHECKLIST.md).

## 6. Reviewer checklist: native UI interaction
Rule: UI is driven by native clicks/keys; JavaScript/ExtJS only for passive waits and reads ([CODE_STYLE](CODE_STYLE.md) 5.1). To verify in review:
1. **Grep gate** over `src/main/java/com/gsl/pages` and `.../flow` for `Ext\.ComponentQuery|setExtJsCombo|setGridCellValue|startEdit|WindowManager`: any new match is a defect; existing matches must be on the dated legacy list (as of 2026-11-25: sub-ledger combo classes, a few voucher/item components).
2. **No ExtJS-first with native fallback**: a `try { Ext... } catch { native }` pattern is a defect (silent substitution, G2/G13/G25).
3. **Tab movement**: native click on the tab label, then an assertion that the tab is active (`x-tab-active`) and a signature field is visible.
4. **Combos**: the code clicks, types and clicks a `x-boundlist` option, then verifies the shown value; a missing option fails.
5. **Run evidence**: in the report's step timeline/action trail you should see real click and type actions (UI action log lines), not a single JS call; with the smallest run on the affected scenarios, confirm values appear in the form before Save and in Actual Results.
6. **Handlers fire**: a scenario that depends on a select/change handler (e.g. TDS applicability, GST category dependent fields) passes only when the real UI event fired; check that the dependent field changed.

## 7. Coverage and reports
`CoverageCatalog` and `reports/runs/<runId>/Voucher_Coverage_Results.xlsx`; per-run `index.html`, `summary.html`, `environment.json`, `logs.zip`; `reports/latest/` mirrors the live run ([LOGGING_AND_REPORTING](execution/LOGGING_AND_REPORTING.md), [AUTOMATION_COVERAGE_MATRIX](coverage/AUTOMATION_COVERAGE_MATRIX.md)). Open the report, click the test (the side bar hides automatically), read Root Cause category, step timeline, Actual Results, DB level boxes, audit sections.

## 8. CI
Jenkins `ENV_NAME` and `BROWSER` parameters, profile per job, Linux Docker Selenium Grid (`allowedProfiles()` in the `Jenkinsfile` must match pom profile ids); Windows Grid not enabled ([windows-grid-readiness](windows-grid-readiness.md), [jenkins-profiles](jenkins-profiles.md)).

## 8a. Fixed dropdowns, option contracts and short DB codes
A fixed dropdown has one enum (label + `dbCode` + the UI default option); a "defaults saved" scenario leaves the control untouched and expects the default's code in the DB, and a non-default scenario selects another value; the run compares the live option list with the enum (exact set, new/missing options reported) and the DB validation asserts the saved short code equals `dbCode()`. A drift row turns the test red (soft step surfaced by `finalizeAsserts`) and the Jenkins JUnit trend shows it as unstable; accepted drift is a `UiKnownIssue`. The comparison helper, the option-sets smoke profile, `option-drift.json` and any email/Slack step are **proposed**; see [DROPDOWN_OPTION_CONTRACT_GUIDE](ui/DROPDOWN_OPTION_CONTRACT_GUIDE.md).

## 9. Definition of done
Compiles; guard/unit tests pass; the smallest relevant scenario ran per data mode (or the mode is reported **not run live**); report reviewed (including the native-interaction checks above); failures re-run only; docs updated; nothing claimed as passed that was not executed.

## Source of Truth
`pom.xml` profiles, `src/test/java/com/tests/**`, `AnnotationMethodInterceptor`, `TestSelectionEngine`, `ExecutionConfig`, `CoverageCatalog`, `Jenkinsfile`, `docs/execution/*`, `docs/conventions/test-quality-guardrails.md`; counts and tier details from the exploration report 2026-11-25.

## Status
Partially Verified: cited classes, profile ids and doc paths were checked to exist; commands were not executed in this pass.

## Last Reviewed
2026-11-25

## Known Gaps
`TODO(verify)`: `-Dtest` vs `suiteXmlFiles` precedence; the native-UI grep gate and mutation-check tooling are not automated; missing unit tests for the snapshot/audit engine; Windows Grid and mobile are not covered.
