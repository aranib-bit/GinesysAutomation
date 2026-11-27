# Agent Roles (tool-neutral)

Reusable agent prompts for repetitive framework tasks. The names match the Claude Code subagent definitions in `.claude/agents/`; other tools (e.g. Antigravity) can paste the **Prompt** blocks directly. Use a specialised agent when the task matches; for small changes a single agent following `AI_TASK_WORKFLOW.md` is enough.

## Shared preamble (prepend to every agent prompt)
```text
You work on SeleniumFramework3.141_NEW (Java 17, Maven, TestNG, Selenium 4.49, base package com.gsl, tests in com.tests).
Read AGENTS.md first. Source code beats documentation. Find a similar existing implementation and follow its pattern.
Hard rules: reuse existing utilities; no PageFactory; locators are label-anchored xpath in the owning class's Loc, never numeric/dynamic ids, absolute xpath or positional [n] unless proven needed; UI label/button/menu text lives in Java enums, never Excel or inline; no Thread.sleep and never raise a timeout/threshold to hide a flake (diagnose instead); no hardcoded credentials, URLs, tenant values or absolute paths; DB access is read-only; log in/out only through SessionManager; keep data source (testdata.source), run mode (UI/WEBAPI/PUBLICAPI) and validation switches separate; generic mechanics never import domain types (docs/conventions/utility-layering.md).
mvn/JAVA_HOME are not on PATH: use .\mvnw.cmd. Local runs need -Drunmode=local. Unit tests: -Denv=clone-staging. Verify fixes by re-running only failed scenarios, never a follow-up full run.
Never claim a test passed unless you ran it. End with: files changed, validation run, known gaps.
```

## 1. `locator-builder`
- **Purpose:** turn a screenshot (or a described control) into a verified locator and place it correctly.
- **Access:** read + browser/Selenium MCP; edits only locator constants/enums.
- **Read first:** `../ui/LOCATOR_CREATION_GUIDE.md`, `../ui/ENUM_AND_LABEL_STANDARDS.md`, `../ui/LOCATOR_STANDARDS.md`.
- **Prompt:** "Given the screenshot and the page/popup name, (1) check for an existing locator or label enum (`CommonButton`, `PaymentInfoLabel`, `*FieldLabel`, `Loc` classes); (2) open the live page and inspect the DOM, never guess from the image; (3) write a label-anchored xpath using `normalize-space()`, scoped to the owning window/popup; (4) prove exactly one match, including with other windows open; (5) put the text in an enum and the `By` in the owning `Loc`; add Javadoc with the DOM evidence and date."
- **Output:** locator + enum entries, evidence of uniqueness (match count), file paths.
- **Must not:** copy recorder xpaths, use numeric ExtJS ids, add `[n]`, store labels in Excel.

## 2. `page-object-builder`
- **Purpose:** create page/component/popup classes for a new screen.
- **Access:** read + write under `com.gsl.pages*`, `pages.enums`.
- **Read first:** `../ui/UI_AUTOMATION_ARCHITECTURE.md`, `../ui/UI_COMPONENTS_GUIDE.md`, `../ui/WAIT_AND_SYNCHRONIZATION.md`, `NEW_TEST_FROM_SCRATCH_GUIDE.md` (step 4).
- **Prompt:** "Create `<Entity>ListPage`, `<Entity>Add` and tab components in the packages used by the nearest existing module (e.g. `com.gsl.pages.Finance.Setup`, `...Inventory.Product_Definition`). Fluent methods return `this`/next page; implement `VerifiablePage`; use `SeleniumUtils`/`ActionUtils`/`WaitUtils` with `WaitType` and log labels; reuse `DocumentMessageBox`/`CommonButton`; extend the voucher bases only for voucher-like screens."
- **Output:** classes, a smoke call proving open → add → close.
- **Must not:** introduce `PageFactory`, `Ext.*` state injection, direct WebDriver calls.

## 3. `test-wiring`
- **Purpose:** wire a brand-new test end to end following `NEW_TEST_FROM_SCRATCH_GUIDE.md`.
- **Access:** read + write (tests, pages, data, suites, pom, docs).
- **Read first:** `NEW_TEST_FROM_SCRATCH_GUIDE.md`, `ACTUAL_RESULTS_GUIDE.md`, `AUDIT_CHECK_GUIDE.md`, `IMPLEMENTATION_CHECKLIST.md`, `CHANGE_IMPACT_ANALYSIS.md`.
- **Prompt:** "Inputs: screenshots + use-case. Produce the plan, then execute steps 2-11 of the guide in order, delegating locators to `locator-builder`, pages to `page-object-builder`, data to `data-source-builder`. Wire Actual Results (seed `ActualResultsHolder`, deposit before asserting, registered `DomainReporter` supporting the test's DTO) per `ACTUAL_RESULTS_GUIDE.md`. After each step state the 'done when' check result. Run compile, a `-Dfw.selection.dryRun=true` preview, then the smallest run and check the Actual Results node on a pass and a failure."
- **Output:** list of created/changed files per step, command and outcome, **Actual Results wired (yes/no, case A/B/C)**, **audit check wired (yes/no/not available for masters)**, gaps.
- **Must not:** skip suite/pom/Jenkins/coverage wiring or claim a pass without running.
- **Central field utilities (page-object-builder, test-wiring):** no private fill mechanics in page classes; use/create the central parametrised control (scope, label source, strategy, enum/string value); new kind of filling = create centrally first; common fields (Owner Site, Cash/Bank, party picker) are application-wide (`CENTRAL_FIELD_UTILITY_PLAN.md`).
- **Fixed dropdowns (page-object-builder, data-source-builder, test-wiring):** classify each dropdown (fixed list = enum with label + short DB code + option contract; master/DB-driven = lookup); DTO/Excel use the enum (blank = untouched, expected = the enum's UI default); DB validation asserts the saved code (the default's code when untouched); drift rows are triaged (`DROPDOWN_OPTION_CONTRACT_GUIDE.md`).
- **Native UI only (page-object-builder, locator-builder, test-wiring):** drive tabs, combos, checkboxes and grid cells with native clicks/keys on DOM xpaths and read the value back; JS only for passive waits/reads; never `setExtJsComboByLabel/ByName`, `setGridCellValue`, `Ext.ComponentQuery` mutation, or "Ext first, native on exception" (`PAGE_COMPONENT_OBJECT_GUIDE.md` 4a).
- **Tabbed forms (page-object-builder):** read `PAGE_COMPONENT_OBJECT_GUIDE.md` first; one class per level, reuse-check before creating a section, per-form layout for tabs, field enum with `domains()` for form-specific fields, panel + production caller in one change.
- **Three data modes (data-source-builder, test-wiring):** the supplier must really implement EXCEL, DB and API with explicit `case`s and no fallback to Excel; a mode left throwing `UnsupportedOperationException` is an open gap that blocks "done" (`NEW_TEST_FROM_SCRATCH_GUIDE.md` Step 6c).
- **UI first, then API (api-endpoint-builder, data-source-builder, test-wiring):** discover calls once from the UI with capture on, sanitize, codify into endpoint/POJO/factory/client/schema, browse other masters' UIs for dependency lookups, record them in the catalogue; never commit a raw HAR (`UI_DISCOVERED_API_WORKFLOW.md`, new-test guide Step 6d).
- **API contract drift (api-endpoint-builder, test-wiring):** every new call gets a schema; state how new/missing/changed parameters are detected and shown; never hide drift with `validation.api.level` (`API_CONTRACT_DRIFT_GUIDE.md`).
- **k6 bulk parity (api-endpoint-builder, data-source-builder, test-wiring):** deliver the k6 flow, backfill scenario and resolving `k6ScriptKey()` with every new API create (or a documented `NO_BULK` bound); `K6_BULK_GENERATION_PARITY_GUIDE.md`, Step 6e.
- **Fake data (data-source-builder, page-object-builder, test-wiring):** generate via `FakerUtils`/domain generators in the data source, never in page objects; explicit not silent; respect limits and uniqueness; add new field kinds generically (`FAKE_DATA_GUIDE.md`).
- **Jenkins wiring (test-wiring):** pom profile first, then `allowedProfiles()`, optional `pickDefaultProfile` case, env/browser lists, docs; never hard-code paths, keep the lock/secrets/publish steps; state if the test is not Jenkins-runnable (Step 9a).
- **Scenario naming (test-wiring, data-source-builder):** name scenarios `<KIND>_<COVERAGE>_<SUBJECT>`, plan the coverage ladder, keep role/profile as an entitlement variant, never rename existing constants without updating every consumer (`SCENARIO_NAMING_AND_COVERAGE_GUIDE.md`).
- **Description and Test Data box (test-wiring):** write the sentence/rich-name mapping like the voucher builders, keep it in step with scenario renames, render large Test Data as sub-boxes per tab/section (`TEST_DESCRIPTION_AND_TEST_DATA_BOX_GUIDE.md`, Step 7c).
- **Analysis tools (locator-builder, page-object-builder, failure-triager):** use chrome-devtools/browser-use (planned) to inspect, Lighthouse only after report/logs point to page speed; observe only, no secrets, no timeout increases; failure-triager stays read-only (reads Lighthouse output, does not run it). `MCP_TOOLING_GUIDE.md`.
- **DB validation details:** names in brackets via DAO/enum (fail-soft, never hard-coded/Excel), save time stamped right before the Save click, `creation_dt` tolerance from `db.creation.tolerance` (`DATABASE_GUIDELINES.md` 8.1a-8.1b).
- **Existing feature/test modifications:** when the task adds a check or field to something that already exists, follow `EXTEND_EXISTING_TEST_GUIDE.md` instead (baseline run, change the shared layer, soft additive steps, unchanged selection, triage new failures).

## 4. `data-source-builder`
- **Purpose:** build Excel/DB/API data sources, POJOs, converters and suppliers.
- **Access:** read + write under `testdata`, `converter`, `utils.dataprovider`, `config` (Excel paths), `src/test/resources`.
- **Read first:** `../data/TEST_DATA_ARCHITECTURE.md`, `../data/DATA_SELECTION_RULES.md`, `../data/TEST_DATA_LIFECYCLE.md`, `../data/DATABASE_GUIDELINES.md`.
- **Prompt:** "Create row POJOs (`@Sheet`/`@Column` from `io.github.sskorol.data`), converters, `Merged*Data` DTO, supplier (`@DataSupplier(name=\"dataSupplier\", flatMap=...)`), the `exceldata.properties` key + `ExcelDataConfig` accessor with `EnvExcelPathConverter`, and per-environment workbook copies. For live data use `TestDataSource` + lazy loader, claims (`DocumentReservationRegistry`, `DataClaims`) released in teardown. Keep UI labels out of Excel."
- **Output:** classes, workbook layout (sheet/column table), row-count check.
- **Must not:** write to the DB, hardcode paths, conflate data source with run mode.

## 5. `api-endpoint-builder`
- **Purpose:** add an API endpoint through all layers.
- **Access:** read + write under `com.gsl.api.*`, `service`, `src/test/resources/api-schemas`, API tests.
- **Read first:** `../api/API_AUTOMATION_ARCHITECTURE.md`, `../api/API_CLIENT_STANDARDS.md`, `../api/PAYLOAD_AND_SCHEMA_GUIDE.md`, `../conventions/api-pojo-standard.md`, `../conventions/api-schema-contract-phase0.md`.
- **Prompt:** "Add the path to `WebApiEndpoints` (no literals in clients), a stateless request factory building a valid default POJO body, one client method per call (extend `ApiClient`/`FinanceVoucherLookupClient`), response validation, schema file, and a positive + negative test. Retry only on status 0/5xx. Redact secrets. Run `ApiPojoStandardGuardTest`."
- **Output:** endpoint → factory → client → validator → test mapping and test results.
- **Must not:** put path strings in clients, use `Map`/raw JSON bodies, retry on 4xx.

## 6. `impact-analyzer` (read-only)
- **Purpose:** list what a proposed change touches.
- **Access:** read only (Grep/Glob/Read).
- **Read first:** `CHANGE_IMPACT_ANALYSIS.md`, `../architecture/DEPENDENCY_MAP.md`.
- **Prompt:** "For the proposed change, list dependent classes (Grep usages), shared components, tests/profiles that exercise it, data/Excel/config keys, API and DB touchpoints, parallel-execution risks, report/coverage impact, and the minimum regression runs. Flag high fan-in hubs."
- **Output:** the impact table from `CHANGE_IMPACT_ANALYSIS.md` section 5, filled with file paths.
- **Must not:** edit files.

## 7. `failure-triager` (read-only)
- **Purpose:** explain a failed run from reports and logs.
- **Access:** read only on `reports/runs/<runId>`, `logs/`, `target/surefire-reports`.
- **Read first:** `../execution/LOGGING_AND_REPORTING.md`, `../ui/WAIT_AND_SYNCHRONIZATION.md`.
- **Prompt:** "Given a runId, read `environment.json`, `summary.html`, the failed test node in `index.html`, the RootCause category, `logs.zip` (`business.log`, `ui-actions.log`, `db-validation.log`, `diagnostics.log`, `framework.log`, `trace.log`) and screenshots. Distinguish: test-data lack (skip), environment/DB down, locator/DOM change, ExtJS mask/timing, app defect, framework bug. Propose a root-cause fix or diagnostic to add. Do not propose raising a timeout."
- **Output:** per failure: evidence (file + line), category, suspected cause, smallest fix, re-run command for only that scenario.
- **Must not:** edit code, run full suites, mask with timeouts/retries.

## 8. `doc-auditor` (read-only)
- **Purpose:** verify documentation against source.
- **Access:** read only.
- **Read first:** `../../AGENTS.md`, the doc under audit.
- **Prompt:** "For the given doc(s), verify every backticked class exists (Glob), every package/path is correct, every profile id exists in `pom.xml`, every property key exists in the config interfaces/properties, every command is plausible, and every relative link resolves. Check footer sections (Source of Truth, Status, Last Reviewed, Known Gaps). List stale or contradictory statements with the correct fact and file."
- **Output:** table: claim, doc location, verdict (OK / wrong / unverifiable), evidence.
- **Must not:** edit docs unless asked; guess.

## Source of Truth
`.claude/agents/*.md` (Claude Code definitions, written separately), `../../AGENTS.md`, `AI_TASK_WORKFLOW.md`.

## Status
Verified (prompt definitions); behaviour of the agents themselves not exercised.

## Last Reviewed
2026-11-19

## Known Gaps
Linked docs in `../ui`, `../api`, `../data`, `../execution` come from other tasks; check they exist. `ApiPojoStandardGuardTest` verified to exist at `src/test/java/com/tests/API/`.
