# AGENTS.md — AI Engineering Rules (SeleniumFramework3.141_NEW)

Mandatory entry point for every AI coding agent. Keep changes small, reuse what exists, and never claim a test passed unless it was executed.

## 1. What this is
Java 17 / Maven / TestNG framework for the **Ginesys ERP** (ExtJS web UI + WebAPI/Finance API). It covers UI, API, DB validation and hybrid tests; the deepest coverage is **Finance** (General / AP / AR Voucher, Document Adjustment, Approval workflow, Account Class/Group), plus Inventory item/group and Procurement receipts. Base package `com.gsl` (framework, `src/main`) and `com.tests` (tests, `src/test`).
Stack (pom.xml is the source of truth; `SKILL.md` and older docs may lag): Selenium 4.49.0, TestNG 7.4.0, ExtentReports 5.0.8, RestAssured 5.4.0, Owner config, ZeroCell + POI, JDBI3 + HikariCP (PostgreSQL/Oracle/MSSQL), Lombok, Log4j2, AspectJ weaver.

## 1a. Core documents (start here, then follow the links)
| Document | Covers |
|---|---|
| [docs/PRD.md](docs/PRD.md) | purpose, users, scope, requirements, non-goals, success criteria, open gaps |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | layers, runtime flows, decisions; links to `docs/architecture/*`, UI/API/data architecture |
| [docs/DESIGN_SYSTEM.md](docs/DESIGN_SYSTEM.md) | UI-automation design system: component levels, locator/label rules, UI style baseline, report visual language, native-UI rule |
| [docs/DATABASE.md](docs/DATABASE.md) | DB access, validation levels, audit, names in brackets, tolerance; links to `docs/data/DATABASE_GUIDELINES.md` |
| [docs/SECURITY.md](docs/SECURITY.md) | secrets, credentials, redaction, environment isolation, known findings and remediation |
| [docs/CODE_STYLE.md](docs/CODE_STYLE.md) | Java/Lombok/naming/logging conventions, guardrails, native-UI grep gate |
| [docs/TESTING.md](docs/TESTING.md) | test layers, guard tests, how to run, tiers, data modes, definition of done |
| [AGENTS.md](AGENTS.md) | this file: mandatory rules and routing; full index in [docs/README.md](docs/README.md) |

## 2. Before making changes
1. Read this file, then the docs for your task type (section 4).
2. Inspect the real source. Docs never override code when they disagree; fix the doc afterwards. The graphify code graph (`graphify-out/GRAPH_REPORT.md`) is fine for initial analysis, but always check the latest code: it can miss uncommitted/untracked files (`git status`, `git ls-files -o --exclude-standard src`) - see [docs/ai/AI_TASK_WORKFLOW.md](docs/ai/AI_TASK_WORKFLOW.md) section 2.
3. Find at least one similar existing implementation (`docs/examples/EXAMPLE_INDEX.md`).
4. Do an impact analysis (`docs/ai/CHANGE_IMPACT_ANALYSIS.md`); write a short plan for non-trivial work.
5. Implement with existing abstractions, run the smallest relevant test first, report files changed + validation done + known limits.

## 3. Hard rules
**General**
- Reuse existing utilities; do not build a parallel framework. Follow existing package/naming conventions — [docs/conventions/naming-conventions.md](docs/conventions/naming-conventions.md).
- Generic mechanics (Excel I/O, Selenium actions, grid interaction) never import domain types; domain rules live near domain code — [docs/conventions/utility-layering.md](docs/conventions/utility-layering.md), [no-duplication](docs/conventions/no-duplication.md).
- Before writing any new test/flow/validator/data source read [docs/conventions/test-quality-guardrails.md](docs/conventions/test-quality-guardrails.md): every PASS needs an assertion, no `catch (Exception ignored)`, every data field consumed, no invented DB defaults, SQL only in DAOs, no dead classes, mutation-check the test once.
- No hardcoded credentials, tenants, URLs, or absolute paths (never `D:\...`); derive from project root / config. Secrets come from `env/<name>/secrets.local.properties`, `-D`, or env vars.
- Never raise a timeout/threshold to silence a warning; fix the detection logic or the real cause. On flakes, capture page state/diagnostics.
- No arbitrary `Thread.sleep()` (61 legacy ones exist — do not add more, do not copy them).
- Do not modify shared framework code (`SeleniumUtils`, `WaitUtils`, `GridColumnMenu`, voucher bases, listeners) without impact analysis.
- Never change DB schema or data from the framework: the DB is read-only here; writes go through UI or API.
- New create/edit/delete flows (vouchers **and** master/setup screens) use a **scenario enum** (`*ScenarioType` + behaviour `*PredicateFactory` + `SHOULD_RUN` in `*FixtureFactory`), a **leveled, soft-assert DB validation layer** (`com.gsl.validation.db.<module>`, `DatabaseLogger`, `ActualResultsHolder`, `ValidationSwitches`) and the **`StepExecutor` Extent node tree** ending in `VoucherSaveFlowSteps.finalizeAsserts`. Excel-only suppliers are for simple/read-only cases. Reference: AR voucher; see `docs/ai/NEW_TEST_FROM_SCRATCH_GUIDE.md` Steps 6-7. **UI validation is part of the same rule:** every new screen/test also gets a data-only UI spec (`VoucherUiSpec` subclass; `SubLedgerUiSpec` for masters), the common stage wired in flow order (`Capture blank-form UI state` after `Open Add Form`, per-tab capture, soft `UI Validation` before `Click Save`) and baseline rows in `Finance/UiStyleBaseline.xlsx`; see `docs/ui/UI_VALIDATION_STANDARDS.md` and `docs/modules/master/SUBLEDGER_UI_VALIDATION_PLAN.md`. Sub-ledger masters (Vendor, Customer, Other, Employee, Channel) exist on disk, not run live; their DB validation still lacks the per-level summary boxes (`docs/data/DATABASE_GUIDELINES.md` 8.1c) (`docs/modules/master/SUBLEDGER_REVIEW_AND_REVISED_PLAN.md`).
- **Every new test must render Actual Results** (pass and fail): seed `ActualResultsHolder`, deposit **before** asserting, and make sure a registered `DomainReporter` supports the test's DTO (extend `FinanceDomainReporter` for voucher-like DTOs; a new holder + renderer + reporter registered in `TestListener.onStart` for a new domain/master). Recipe: [docs/ai/ACTUAL_RESULTS_GUIDE.md](docs/ai/ACTUAL_RESULTS_GUIDE.md).
- **Audit check for every voucher create/edit/delete/revert test:** declare the expected `aud2_*` change (`ExpectedChangeSet`), run the soft `Database Snapshot Validation` (and `API Audit Validation` when `db.available=no`), record `AuditStateSummary`, tag `AppFeature.AUDIT`. A new table with an aud2 shadow must also go into `Aud2SnapshotDao.AuditFk` or audit coverage is silently lost. Sub-ledger masters have the generalised `aud2_finsl` check (not run live, no API audit); other masters have none: say so, do not claim it. `validation.audit.enabled` does not disable the snapshot's aud2 pass. Recipe: [docs/ai/AUDIT_CHECK_GUIDE.md](docs/ai/AUDIT_CHECK_GUIDE.md).
- **Modifying existing tests:** never fork a test into a twin. Change the shared layer (predicate/flow step) so all scenarios inherit it; new steps are soft, uniquely named, in node order, with existing step names/order/selection unchanged; baseline-run first; a newly red test is triaged (not loosened) and only affected scenarios are re-run. See [docs/ai/EXTEND_EXISTING_TEST_GUIDE.md](docs/ai/EXTEND_EXISTING_TEST_GUIDE.md).
- **DB validation output:** show names in brackets next to codes (`glcode = 7  (Cash Main)`), resolved via JDBI DAO or the owning enum, never hard-coded or from Excel; stamp the save time right before the Save click and compare it with `creation_dt` using the config value `db.creation.tolerance` (never a literal, never raised to hide a failure). See `docs/data/DATABASE_GUIDELINES.md` 8.1a-8.1b.
- **Tabbed forms:** model Window -> header + Detail Information -> Tab -> Section/Sub-tab/Grid -> Field; reuse sections by parametrising (label enum / layout mode), declare which tabs a form has in one per-form layout (an absent tab fails loudly) and which form a field applies to in the field enum (`domains()`); no mixed-bag or per-master copies, no dead panels. See [docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md](docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md).
- **UI first, then API:** API calls are discovered once by driving the UI with capture on, codified (sanitized sample, endpoint, POJO, factory, client, schema), then reused; dependencies owned by other masters are found by browsing those masters' UIs. Never invent an endpoint or commit a raw HAR. See `docs/api/UI_DISCOVERED_API_WORKFLOW.md` and `docs/ai/NEW_TEST_FROM_SCRATCH_GUIDE.md` Step 6d.
- **Test description and Test Data box:** title `[<TestCaseId>-<NN>] <sentence> [i/n]` built from the scenario like the Finance Voucher builders; the Test Data box is clean and, for large data, split into sub-boxes per tab/section; renaming a scenario also means updating its description mapping. See `docs/execution/TEST_DESCRIPTION_AND_TEST_DATA_BOX_GUIDE.md`.
- **Scenario naming:** new scenario constants are named `<KIND>_<COVERAGE>_<SUBJECT>` (coverage: UI_MANDATORY, BUSINESS_MANDATORY, UI_AND_BUSINESS_MANDATORY, TAB_FULL_<TAB>, ALL_FIELDS); no role/profile names in constants; existing names are renamed only in a reviewed change that updates every consumer. See `docs/data/SCENARIO_NAMING_AND_COVERAGE_GUIDE.md`.
- **Jenkins wiring:** a new test is not wired until its pom profile id is in `allowedProfiles()` of the `Jenkinsfile` (plus a `pickDefaultProfile` case/job and docs if it has its own job), or it is added to `JenkinsProfileSyncTest.LOCAL_ONLY` (guard test, run with `-Denv=clone-staging`). See Step 9a of `docs/ai/NEW_TEST_FROM_SCRATCH_GUIDE.md`.
- **Fake data:** generated values (names, phones, identifiers, amounts) come from `FakerUtils` / domain generators, planned per field, explicit not silent, valid, within length limits, unique where needed, seeded and logged; never inside page objects; new field kinds are added generically. See `docs/data/FAKE_DATA_GUIDE.md`.
- **Analysis tools:** chrome-devtools + browser-use MCP (planned) for initial UI analysis, Lighthouse for page-quality triage of failing tests; they observe only, never drive test state, never justify raising a timeout. axe DevTools and mitmproxy are under evaluation and not part of the process. See `docs/ai/MCP_TOOLING_GUIDE.md`.
- **k6 bulk parity:** a new API create/backfill is not done until its k6 flow + `scenarios/backfill/<key>.js` + resolving `k6ScriptKey()` exist (or a documented no-bulk decision with a quantity bound); otherwise bulk fill fails at run time. See `docs/api/K6_BULK_GENERATION_PARITY_GUIDE.md` and Step 6e.
- **API contract drift:** a new, missing or changed request/response parameter must surface as a visible report row, never be silently ignored; new response fields are not detected today (open gap). Never relax `validation.api.level` to hide drift. See `docs/api/API_CONTRACT_DRIFT_GUIDE.md`.
- **Three data modes:** a new test's supplier must really implement `testdata.source` EXCEL, DB **and** API with explicit `case`s and no `default`/fallback to Excel; a missing mode (e.g. today's `ApiVendorDataSource` throwing `UnsupportedOperationException`) is an open gap that blocks "done". See `docs/ai/NEW_TEST_FROM_SCRATCH_GUIDE.md` Step 6c.
- Keep **data source** (`testdata.source` EXCEL/DB/API), **run mode** (UI/WebAPI/PublicAPI) and **validation** (ui/api/db switches) as three separate concerns.

**Locators & labels** — see [docs/ui/LOCATOR_CREATION_GUIDE.md](docs/ui/LOCATOR_CREATION_GUIDE.md) and [docs/ui/ENUM_AND_LABEL_STANDARDS.md](docs/ui/ENUM_AND_LABEL_STANDARDS.md)
- No `PageFactory`/`@FindBy`. Locators are `private static final By` in the owning class's nested `Loc` class.
- XPath anchored on visible label text with `normalize-space()`, scoped to the owning window/popup. No numeric/dynamic ExtJS ids, no absolute xpath, no `[1]/[2]` positional predicates unless proven necessary, no recorder-copied xpaths.
- Hardcoded UI text (button/field/menu/column labels, popup titles) lives in **Java enums**, never in Excel or inline literals.
- **Central field utilities:** never write a private `setCombo`/picker/text/date mechanic in a page class. Use (or first create) the central control with parameters (container scope, label from the caller's label source, strategy, value: an **enum constant** for fixed lists, a string for DB/API lookups). A new kind of data filling = create the central utility first, then use it. Fields common to many screens (Owner Site, Cash/Bank, vendor/party selection, document scheme, date, reference, remarks) are application-wide components, not voucher-only code. See [docs/ui/CENTRAL_FIELD_UTILITY_PLAN.md](docs/ui/CENTRAL_FIELD_UTILITY_PLAN.md).
- **Fixed dropdown lists = one enum each, with the short DB code:** `label()` exact on-screen text (application order), `dbCode()` stored value, non-throwing `fromDbCode()`; never a `String`/local `List`. The live option list is compared with the enum (a new/removed/renamed option is reported as `NEW_IN_APP`/`MISSING_IN_APP`), and DB validation asserts the saved short code equals `dbCode()` (an unknown saved code is reported). The enum marks the **UI default option** (pre-selected; saved when the test changes nothing): blank data = leave the control untouched and expect the default's code in the DB, with a "defaults saved" scenario plus a non-default scenario. Master/DB-driven lists (trade group, purchase term, tax region, ledgers) are **not** enums. See [docs/ui/DROPDOWN_OPTION_CONTRACT_GUIDE.md](docs/ui/DROPDOWN_OPTION_CONTRACT_GUIDE.md).
- **Native UI only:** drive the UI with Selenium clicks/keys on DOM xpaths through `SeleniumUtils`/`ActionUtils`/`WaitUtils`; ExtJS JavaScript is for **passive waits/reads only** (`waitForExtJS`, `waitForPageLoad`, DOM reads). Never use `ExtJsUtils.setExtJsComboByLabel/ByName`, `setGridCellValue`, `Ext.ComponentQuery` select/`setValue`, `Ext.WindowManager`, `plugin.startEdit`, `rec.set`/`store.add`, and never "Ext first, native on exception". Tab movement = native click + assert `x-tab-active`; combos = type, click the `x-boundlist` `td[@data-qtip]` option, read the value back. Legacy still using it (migrate, do not copy): nine sub-ledger classes, `APVoucherSubLedgerInformation`, `GeneralVoucherExpenseIncomeDetail`, script grid openers in `JavascriptExecutorUtils`. See [docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md](docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md) 4a.

**Sessions & parallelism**
- Log in/out only through `SessionManager`/`SessionPool` (direct `HomePage.logoutFromApplication()` starved the `UserPool`).
- Keep `@DataSupplier(runInParallel=false)` unless `SessionPool` accounts for it; launch test JVMs outside Claude's process tree.

**API** — [docs/api/API_AUTOMATION_ARCHITECTURE.md](docs/api/API_AUTOMATION_ARCHITECTURE.md)
- Endpoint registry (`WebApiEndpoints`) → request factory → client → service; POJO bodies; follow [api-pojo-standard](docs/conventions/api-pojo-standard.md). The WebAPI host must match the UI host of the environment.

**Execution & validation**
- Run: `.\mvnw.cmd` (mvn/JAVA_HOME are not on PATH), always `-Denv=<name>`; local browser needs `-Drunmode=local`. Unit tests: `-Denv=clone-staging`.
- Verify a fix by re-running only the failed scenarios; do **not** follow with a full-suite run.
- Never state tests passed unless executed; say what was not run.

## 4. Task routing (read in this order)
| Task | Read |
|---|---|
| **Add a check/field/scenario to an EXISTING feature or test** (audit, Actual Results, UI validation, DB level) | `docs/ai/EXTEND_EXISTING_TEST_GUIDE.md`, then the matching guide (`AUDIT_CHECK_GUIDE.md`, `ACTUAL_RESULTS_GUIDE.md`, `docs/ui/UI_VALIDATION_STANDARDS.md`), `docs/ai/CHANGE_IMPACT_ANALYSIS.md` |
| **New test/screen from scratch** | `docs/ai/NEW_TEST_FROM_SCRATCH_GUIDE.md`, `docs/ai/ACTUAL_RESULTS_GUIDE.md`, `docs/ai/AUDIT_CHECK_GUIDE.md`, `docs/ai/VALIDATION_CHECKLIST.md`, `docs/ui/UI_VALIDATION_STANDARDS.md`, `docs/data/DATABASE_GUIDELINES.md`, `docs/execution/LOGGING_AND_REPORTING.md`, `docs/ui/LOCATOR_CREATION_GUIDE.md`, `docs/ui/ENUM_AND_LABEL_STANDARDS.md`, `docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md` (tabbed forms), `docs/architecture/PROJECT_STRUCTURE.md`; if the screen has an attachment paperclip: `docs/modules/finance/ATTACHMENT_FRAMEWORK_GUIDE.md`; any Edit scenario (claim / date / expected outcome): `docs/modules/finance/EDIT_RULES.md` (add or change the rule in `com.gsl.rules.edit`, never in a data source) |
| UI | `docs/architecture/FRAMEWORK_OVERVIEW.md`, `docs/ui/UI_AUTOMATION_ARCHITECTURE.md`, `LOCATOR_STANDARDS.md`, `UI_COMPONENTS_GUIDE.md`, `WAIT_AND_SYNCHRONIZATION.md`, module doc, `UI_IMPLEMENTATION_EXAMPLES.md` |
| API | `docs/api/*` (architecture, client, payload/schema, validation, examples), module doc |
| Test data / DB | `docs/data/*` (architecture, selection rules, DB guidelines, lifecycle) |
| Hybrid | UI + API + data docs, `docs/examples/HYBRID_TEST_EXAMPLE.md`, `docs/ai/VALIDATION_CHECKLIST.md` |
| Domain | `docs/domain/*`, `docs/modules/finance/*` (GV, AP, AR, Cash/Bank, Document Adjustment, Approval) |
| Master / sub-ledger / Inventory | `docs/modules/master/*` (`MASTER_DATA_OVERVIEW`, `LEDGER_AND_SUBLEDGER`, `SUBLEDGER_REVIEW_AND_REVISED_PLAN`, `SUBLEDGER_UI_VALIDATION_PLAN`), `docs/modules/inventory/INVENTORY_MODULE_OVERVIEW.md` |
| Run / debug / CI | `docs/execution/*` (execution, TestNG suites, configuration, logging/reporting, Jenkins) |
| Coverage gaps | `docs/coverage/*` |
| Review / workflow | `docs/ai/*` (workflow, impact, checklists, decision log, agent roles) |
| Finding a doc | [docs/README.md](docs/README.md) (index of every docs folder and file) |

Reusable agents (Claude Code: `.claude/agents/`; other tools: `docs/ai/AGENT_ROLES.md`): locator-builder, page-object-builder, test-wiring, data-source-builder, api-endpoint-builder, impact-analyzer, failure-triager, doc-auditor.

## 5. Quick facts
- Selection: `@FrameworkAnnotation` + `@TestCaseId`; filter with `-Dfw.module/.subModule/.group/.operation/.scope/.type`, `-Dgv.group|arv.group|apv.group|gv.edit.group` (MANDATORY, REGRESSION_PHASE1..3).
- Environments: `src/test/resources/env/<name>/` (`staging`, `clone-staging`, `qaprod`, `feature-01..08`); `qaprod` has no DB (`db.available=no`, `testdata.source=API`).
- Reports: `reports/runs/<runId>/` (`index.html`, `summary.html`, `logs.zip`, `environment.json`); `reports/latest/` mirrors the live run. In `index.html` clicking a test hides the side bar automatically (`sidebar-toggle.js`; **Show side bar** restores it). Step titles show `<name> (<duration>)`; sub-nodes may be content nodes (`ExtentLogger.infoHtmlOnChildNode`), not steps; every DB level has its own green ✓/✗ summary box; audit shows `Audit Trail`, `Audit Trail — Field-Level Detail`, `Full Validation Details` (see `docs/execution/LOGGING_AND_REPORTING.md` 3.1, `docs/data/DATABASE_GUIDELINES.md` 8.1, `docs/ai/AUDIT_CHECK_GUIDE.md` 6a).
- Known open issues and stale items are listed in each doc's *Known Gaps*; update the doc when you change behaviour. A new scenario constant, validator, report node or `ExecutionGroup` => update the module doc, the coverage matrix and the checklists (`docs/ai/VALIDATION_CHECKLIST.md`, `IMPLEMENTATION_CHECKLIST.md`).

## Source of Truth
`pom.xml`, `src/main/java/com/gsl`, `src/test/java/com/tests`, `docs/conventions/*`, project CLAUDE.md, memory notes.

## Status
Verified against exploration of 2026-11-19; individual docs carry their own status.

## Last Reviewed
2026-11-19

## Known Gaps
Links point to docs generated in the same pass; run the `doc-auditor` agent to confirm every link and class name.
