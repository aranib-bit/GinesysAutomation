# Implementation Checklist

Tick every item (or write why it is N/A) before reporting a change complete.

## Understanding
- [ ] Requirement understood; inputs (screenshots, use-case md, Excel) read.
- [ ] `AGENTS.md` and the routed docs read (`AI_TASK_WORKFLOW.md`).
- [ ] Existing implementation inspected in source (code beats docs). If the graphify graph was used for the first analysis, the latest code was checked (`git status`, untracked files, commit in `GRAPH_REPORT.md` vs `git log -1`) because uncommitted code may not be in the graph.
- [ ] A similar example identified (`../examples/EXAMPLE_INDEX.md`).
- [ ] Architecture layers and reusable components identified.
- [ ] Impact analysis done (`CHANGE_IMPACT_ANALYSIS.md`).

## Code
- [ ] Follows existing package and naming conventions ([naming-conventions.md](../conventions/naming-conventions.md)): every new class/id/suite/profile checked against its row; known-inconsistent forms not copied.
- [ ] No duplicated utility (searched for an existing one first; `../conventions/no-duplication.md`).
- [ ] Generic mechanics kept separate from domain logic (`../conventions/utility-layering.md`).
- [ ] Locators in the owning `Loc`/constants; xpath anchored on label text, `normalize-space()`, scoped; no numeric ids, no absolute xpath, no `[n]` positional unless proven needed.
- [ ] UI label/button/menu text in an enum, not Excel and not an inline literal.
- [ ] Field filling goes through central parametrised controls ([CENTRAL_FIELD_UTILITY_PLAN](../ui/CENTRAL_FIELD_UTILITY_PLAN.md)): no new private `setCombo`/picker/text/date mechanic in a page class; a new kind of filling was created centrally first (scope, label source, strategy, value as parameters, read-back, read methods) and added to the catalogue; common fields (Owner Site, Cash/Bank, party picker) reused, not copied.
- [ ] Every fixed dropdown list has one enum (exact labels, application order) used by DTO/Excel/page/tests and declared as the field's option contract (live list vs enum: new/removed/renamed option is reported); the enum marks the UI default option (blank data = control untouched, expected = default; "defaults saved" scenario + non-default scenario; default read back before Save), the enum also holds the short DB code (`dbCode()`/`fromDbCode()`) and the DB validation asserts the saved code equals it; master/DB-driven lists are resolved from DB/API, not enums ([DROPDOWN_OPTION_CONTRACT_GUIDE](../ui/DROPDOWN_OPTION_CONTRACT_GUIDE.md)).
- [ ] Interactions via `SeleniumUtils` / `ActionUtils` / `WaitUtils` with a `WaitType` and log label; no `Thread.sleep`, no timeout raised to mask a flake.
- [ ] Native Selenium Actions/DOM, not `Ext.*` state injection: tab movement and every field entry are clicks/keys with a read-back (tab `x-tab-active`, combo value); JS only for passive waits/reads; no "Ext first, native on exception"; no `setExtJsComboByLabel/ByName`, `setGridCellValue`, `Ext.ComponentQuery` mutation ([PAGE_COMPONENT_OBJECT_GUIDE](../ui/PAGE_COMPONENT_OBJECT_GUIDE.md) 4a).
- [ ] No `PageFactory`, no hardcoded credentials, URLs, tenant values, absolute paths (`D:\...`).
- [ ] Test data values in Excel/config; they are not hardcoded in code.
- [ ] Data source, run mode and validation kept as separate concerns.
- [ ] The supplier really implements EXCEL, DB **and** API (explicit `case`s, no `default`/fallback to Excel, no cross-mode catch); no mode is left throwing `UnsupportedOperationException` (an unimplemented mode is an open gap that blocks "done"; Step 6c).
- [ ] API calls the new test needs come from a one-time UI recording (sanitized sample, endpoint, POJO, factory, client, schema); lookups owned by other masters were discovered by browsing those UIs and are in the catalogue; no raw HAR or secret committed (`docs/api/UI_DISCOVERED_API_WORKFLOW.md`).
- [ ] k6 bulk parity: every new backfill/API create has a k6 flow + `scenarios/backfill/<key>.js` + resolving `k6ScriptKey()` (or a documented `NO_BULK` with a quantity bound), body template in `K6ContractTest`, parity row updated (`docs/api/K6_BULK_GENERATION_PARITY_GUIDE.md`).
- [ ] Generated fields use `FakerUtils`/domain generators (not in page objects), are valid, within limits, unique where needed, seeded and logged, and any new field kind was added generically (`docs/data/FAKE_DATA_GUIDE.md`).
- [ ] Jenkins: pom profile id exists and is added to `allowedProfiles()` (plus `pickDefaultProfile` case/job, env lists if new, `docs/jenkins-profiles.md`), or add it to `JenkinsProfileSyncTest.LOCAL_ONLY` as a recorded local-only decision (new-test guide Step 9a).
- [ ] Scenario constants follow the kind/coverage grammar (UI/business mandatory, tab full, all fields), the whole coverage ladder is planned, and no role/profile name is embedded (`docs/data/SCENARIO_NAMING_AND_COVERAGE_GUIDE.md`).
- [ ] Test title/description follow the voucher convention (`[<TestCaseId>-<NN>] <sentence> [i/n]`, rich-name tokens), the sentence mapping is updated with any scenario rename, and the Test Data box is clean (sub-boxes per tab/section for large data) (`docs/execution/TEST_DESCRIPTION_AND_TEST_DATA_BOX_GUIDE.md`).
- [ ] Each new API call has a schema, and the plan says how new/missing/changed request or response parameters will be noticed and reported (`docs/api/API_CONTRACT_DRIFT_GUIDE.md`); new-field detection gap noted if not built.
- [ ] Tabbed form components follow [PAGE_COMPONENT_OBJECT_GUIDE](../ui/PAGE_COMPONENT_OBJECT_GUIDE.md): one class per level, reuse-check done, per-form layout for tabs, form-specific fields declared with their forms, every new panel has a production caller, every DTO field consumed.
- [ ] Login/logout through `SessionManager` (not direct `HomePage.logoutFromApplication()`).
- [ ] DB access read-only; SQL bound with `@Bind`/`bindList`, no string concatenation.
- [ ] Claims/reservations released in teardown when data is reserved.
- [ ] Logging/report steps added (`ReportLogger`, `StepExecutor`) where required; step names stable.
- [ ] `@FrameworkAnnotation` + `@TestCaseId` present; module/subModule registered in `SubModuleResolver` if new.
- [ ] Lombok used for boilerplate; TestNG (not JUnit).
- [ ] Test-quality guardrails satisfied ([test-quality-guardrails.md](../conventions/test-quality-guardrails.md)): no `catch (Exception ignored)`; no PASS log without an assertion; no constant `return true`; negative scenarios assert expected message + no persisted row; every DTO field consumed by a step; no invented `orElse` defaults; SQL only in DAOs; no domain `instanceof`/literals in generic classes; no copy-pasted test bodies.

## Wiring
- [ ] Suite XML (4 listeners) and `pom.xml` profile added/updated if a new suite is needed.
- [ ] `Jenkinsfile` `allowedProfiles()` and `docs/jenkins-profiles.md` updated if a profile is CI-visible.
- [ ] Excel workbook + `exceldata.properties` key + `ExcelDataConfig` accessor + every `env/<name>/data/` copy that needs it.
- [ ] Coverage catalog (`CoverageCatalog`) and `*ExecutionGroup` updated for every scenario-enum flow (voucher-like **and** master/setup screens), not only vouchers.
- [ ] Create/edit/delete flow uses a scenario enum (`*ScenarioType`: template loader + behaviour predicate), `SHOULD_RUN` case per test method, `*LiveDbRefs` for any new data (`NEW_TEST_FROM_SCRATCH_GUIDE.md` Step 6; 8-step "adding a scenario" checklist).
- [ ] DB validation is leveled (L1 header, L2 child/detail), soft-asserted, reported via `DatabaseLogger`/`ActualResultsHolder`, gated by `ValidationSwitches.run(Area.DB)` and `db.available`/`validation.nodb.mode`.
- [ ] UI validation for the new screen/test: spec (`VoucherUiSpec` subclass; `SubLedgerUiSpec` / `SubLedgerUiValidationStage` exist for masters as of 2026-11-24, `SubLedger` baseline rows `TODO(verify)`), stage wired in flow order (`Capture blank-form UI state` after `Open Add Form`, per-tab/section capture, soft `UI Validation` before `Click Save`), baseline rows in `Finance/UiStyleBaseline.xlsx` in every env copy (or visible SKIP), `UiStyleScope` set in the page constructor, `UiSoftAssertGuardTest` covers any new stage class, GV/AR/AP results unchanged (`../ui/UI_VALIDATION_STANDARDS.md`).
- [ ] DB validation/Actual Results show names in brackets next to codes, resolved via JDBI DAO/enum (not hard-coded, not Excel), fail-soft; `saveStartTime` stamped right before the Save click (`clickSave`'s `beforeSave`) and passed to the validator; creation_dt tolerance read from `db.creation.tolerance` (`FinanceConfig`), no literal ([DATABASE_GUIDELINES](../data/DATABASE_GUIDELINES.md) 8.1a-8.1b).
- [ ] Every DB validation level prints banner + SQL block + data table + its own green ✓/✗ "Level N — <table> field checks" summary box (+ the "field checks deferred" line when soft); see [DATABASE_GUIDELINES](../data/DATABASE_GUIDELINES.md) section 8.1.
- [ ] Actual Results wired ([ACTUAL_RESULTS_GUIDE](ACTUAL_RESULTS_GUIDE.md)): holder seeded (`setVoucherType` short code, `setTestData`), validators deposit **before** asserting, the test's DTO is `supports`ed by a registered `DomainReporter` (`FinanceDomainReporter` for AP/AR/GV; a new holder + renderer + reporter registered in `TestListener.onStart` for a new domain/master), new holder fields added to `isCompletelyUntouched`, paired with an Expected Results logger.
- [ ] Audit check ([AUDIT_CHECK_GUIDE](AUDIT_CHECK_GUIDE.md)): `ExpectedChangeSet` (`*ChangeSets`) declared for the operation, BEFORE/AFTER snapshot via `SnapshotService(new Aud2SnapshotDao())` in a soft `Database Snapshot Validation` step, `AuditStateSummary` line recorded, `API Audit Validation` for `db.available=no`, new `aud2_` table added to `VoucherPersistenceMapFactory` **and** `Aud2SnapshotDao.AuditFk`, test tagged `AppFeature.AUDIT`; a master extends the generalised sub-ledger engine (`SubLedgerPersistenceMapFactory`, `SubLedgerDocumentContextResolver`, `SubLedgerCreateChangeSets`, `aud2_finsl` Level 4) and states what is not covered (no API audit for masters).
- [ ] Master DB validation follows the per-level standard (banner, SQL block, data table, green ✓/✗ box, deferral line, honest verdict **after** the assertions, real values deposited to `SubLedgerActualResultsHolder`, not constants): today's `SubLedgerDbValidator` does not yet, see [DATABASE_GUIDELINES](../data/DATABASE_GUIDELINES.md) 8.1c.
- [ ] New/changed DB column handled explicitly (DAO + model + assertion, or snapshot `ColumnRule`), with a mutation check ([DATABASE_GUIDELINES](../data/DATABASE_GUIDELINES.md) 8.4a).
- [ ] Flow wraps validation in `softStep(..., Kind.<...>)` and ends with `VoucherSaveFlowSteps.finalizeAsserts(ctx)`; report node tree follows the standard order with stable `StepExecutor` step names.
- [ ] New scenario / validator / report node / `ExecutionGroup` => module doc, coverage matrix and these checklists updated.

- [ ] Edit scenario: claim eligibility, date choice and expected rejection come from the central rules (`com.gsl.rules.edit`, [EDIT_RULES](../modules/finance/EDIT_RULES.md)); a new business rule is added to the catalogue with unit tests, not copied into a data source.
- [ ] Document with a paperclip: attachment covered by two tagged tests (`AppFeature.ATTACHMENT`, 1 Create + 1 Edit, one data row each) listed in `testng-attachment.xml`; other tests of the document do not attach ([ATTACHMENT_FRAMEWORK_GUIDE](../modules/finance/ATTACHMENT_FRAMEWORK_GUIDE.md)).

## Close-out
- [ ] Compiles (`.\mvnw.cmd -q compile`).
- [ ] Zero-reference grep run for every new class (`grep -rn "<ClassName>" src` shows a non-self production reference); no dead parallel layer left behind.
- [ ] Mutation check done: the test was seen to FAIL once when the app path/data was deliberately broken (guardrail G6).
- [ ] `VALIDATION_CHECKLIST.md` completed.
- [ ] Docs updated if architecture/convention changed; `DECISION_LOG.md` row added if a decision changed.
- [ ] Report lists files changed, validation run, and gaps.

## Source of Truth
`../../AGENTS.md`, `../conventions/*`, memory feedback notes.

## Status
Verified (checklist).

## Last Reviewed
2026-11-20

## Known Gaps
Scenario/validator items for master screens refer to sub-ledger classes: Vendor and (as of 2026-11-24) Customer/Channel/Other/Employee exist on disk, not run live (`../modules/master/SUBLEDGER_REVIEW_AND_REVISED_PLAN.md`). Vendor has no `CoverageCatalog` row and no `SubLedgerExecutionGroup` yet (`TODO(verify)`). Master UI validation classes (`SubLedgerUiSpec`, `SubLedgerUiSpecRegistry`, `SubLedgerUiValidationStage`) exist; the `SubLedger` baseline sheet rows are `TODO(verify)` (`../modules/master/SUBLEDGER_UI_VALIDATION_PLAN.md`). The master DB validator lacks per-level summary boxes (8.1c).
