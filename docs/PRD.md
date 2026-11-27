# PRD - Ginesys Automation Framework (SeleniumFramework3.141_NEW)

Product requirements for the automation framework itself. Entry doc: it states what the framework must do and for whom, and links the detail docs; it does not repeat them. Start at [../AGENTS.md](../AGENTS.md), index at [README.md](README.md).

## 1. Purpose
A Java 17 / Maven / TestNG framework that automates the **GINESYS ERP** (ExtJS web UI plus WebAPI/Finance API) with UI, API, DB-validation and hybrid tests, produces honest, diagnosable reports, and can be extended safely by engineers and AI agents.

## 2. Users
| User | Needs |
|---|---|
| QA / automation engineers | add and extend tests quickly following existing patterns; run the smallest relevant test; read a report and know why something failed |
| Jenkins job users | run a profile against an environment without repository access; get `reports/latest` and artifacts |
| AI coding agents (Claude Code, Antigravity) | verified rules and recipes ([AGENTS.md](../AGENTS.md), [ai/NEW_TEST_FROM_SCRATCH_GUIDE.md](ai/NEW_TEST_FROM_SCRATCH_GUIDE.md), [ai/EXTEND_EXISTING_TEST_GUIDE.md](ai/EXTEND_EXISTING_TEST_GUIDE.md)) |

## 3. Scope
**In scope (read from code and docs):**
- Finance: General Voucher, AP Voucher, AR Voucher, Document Adjustment, Approval workflow (AP), Account Class / Account Group setup, sub-ledger masters (Vendor, Customer, Channel, Sub Ledger Other, Sub Ledger Employee). See [modules/finance/](modules/finance/FINANCE_MODULE_OVERVIEW.md), [modules/master/](modules/master/MASTER_DATA_OVERVIEW.md).
- Smaller coverage: Inventory (group, item), Procurement (receipts, GRC), Admin navigation ([modules/inventory/INVENTORY_MODULE_OVERVIEW.md](modules/inventory/INVENTORY_MODULE_OVERVIEW.md)).
- Contexts: WEB, WEBAPI (token login), PUBLICAPI (OAuth2 client credentials, authentication only today), MOBILE (placeholder), MULTI.
- API-driven data backfill and k6 integration under `performance/k6` ([data/TEST_DATA_LIFECYCLE.md](data/TEST_DATA_LIFECYCLE.md)).
- Environments with a folder under `src/test/resources/env/`: `staging`, `clone-staging`, `qaprod`, `feature-01..08`. `TestEnvironment` also lists `mnt-01`, `oracle-staging`, `oracle-mnt` (no folder, not runnable). See [execution/CONFIGURATION_AND_ENVIRONMENTS.md](execution/CONFIGURATION_AND_ENVIRONMENTS.md).

**Out of scope / not present:** POS automation (none), mobile/Appium tests (placeholder only), PUBLICAPI business endpoints, a Windows Selenium Grid in CI ([windows-grid-readiness.md](windows-grid-readiness.md)).

## 4. Functional requirements
| # | Requirement | Detail |
|---|---|---|
| F1 | Three test-data modes | `testdata.source` = `EXCEL` \| `DB` \| `API`; every new test implements all three, no silent fallback ([ai/NEW_TEST_FROM_SCRATCH_GUIDE.md](ai/NEW_TEST_FROM_SCRATCH_GUIDE.md) Step 6c, [data/TEST_DATA_ARCHITECTURE.md](data/TEST_DATA_ARCHITECTURE.md)) |
| F2 | Scenario model and tiers | scenario enum per test case; tiers `MANDATORY`, `REGRESSION_PHASE1..3`; selection by `-D<x>.group`, `fw.*` filters ([execution/TESTNG_SUITE_GUIDE.md](execution/TESTNG_SUITE_GUIDE.md)) |
| F3 | Validations | UI contract validation (soft), leveled DB validation, snapshot + audit (`aud2_*`) validation, API validation; each switchable ([ui/UI_VALIDATION_STANDARDS.md](ui/UI_VALIDATION_STANDARDS.md), [ai/AUDIT_CHECK_GUIDE.md](ai/AUDIT_CHECK_GUIDE.md)) |
| F4 | Reporting | Extent report per run with Expected Results, Actual Results, per-level DB summaries, audit sections, root-cause banner, logs/screenshots ([execution/LOGGING_AND_REPORTING.md](execution/LOGGING_AND_REPORTING.md), [ai/ACTUAL_RESULTS_GUIDE.md](ai/ACTUAL_RESULTS_GUIDE.md)) |
| F5 | Sessions and users | pooled browser sessions and `UserPool` users, login/logout only through `SessionManager` ([ui/UI_AUTOMATION_ARCHITECTURE.md](ui/UI_AUTOMATION_ARCHITECTURE.md)) |
| F6 | Execution | Maven profiles, per-environment config (`-Denv`), local / Docker Grid run modes, Jenkins pipeline ([execution/TEST_EXECUTION_GUIDE.md](execution/TEST_EXECUTION_GUIDE.md), [execution/JENKINS_PIPELINE_GUIDE.md](execution/JENKINS_PIPELINE_GUIDE.md)) |
| F7 | Extensibility | documented recipes for a new test, a new page/tab component, a new endpoint, a retrofit of an existing test ([ui/PAGE_COMPONENT_OBJECT_GUIDE.md](ui/PAGE_COMPONENT_OBJECT_GUIDE.md), [examples/EXAMPLE_INDEX.md](examples/EXAMPLE_INDEX.md)) |
| F8 | Coverage visibility | `Voucher_Coverage_Results.xlsx` per run, `CoverageCatalog`, coverage matrices ([coverage/AUTOMATION_COVERAGE_MATRIX.md](coverage/AUTOMATION_COVERAGE_MATRIX.md)) |

## 5. Non-functional requirements
- **Honest results:** a green test must be able to fail (guardrails G1-G25, [conventions/test-quality-guardrails.md](conventions/test-quality-guardrails.md)); a pass after retry is visible; unreached steps show SKIP, not PASS.
- **Diagnosability:** failures are classified (`RootCauseClassifier`), with action trail, page state and logs; never fix a flake by raising a timeout.
- **Fast verification:** re-run only the failed scenarios; no follow-up full run.
- **Stability on shared environments:** conservative parallelism, session/licence caps (`execution.properties`: 5 Linux / 2 Windows sessions), user-pool starvation detection.
- **Native UI interaction:** drive the UI with real clicks/keys; JavaScript only for passive waits and reads ([DESIGN_SYSTEM.md](DESIGN_SYSTEM.md)).
- **Security:** secrets outside git, redaction in logs, environment isolation ([SECURITY.md](SECURITY.md) once present; see [execution/CONFIGURATION_AND_ENVIRONMENTS.md](execution/CONFIGURATION_AND_ENVIRONMENTS.md) meanwhile).
- **Maintainability:** one pattern per concern, no duplicated utilities, generic vs domain layering ([conventions/utility-layering.md](conventions/utility-layering.md), [conventions/no-duplication.md](conventions/no-duplication.md)).

## 6. Non-goals and constraints
- No `PageFactory` / `@FindBy`; no hard-coded credentials, URLs, paths; no UI label text in Excel (enums, [ui/ENUM_AND_LABEL_STANDARDS.md](ui/ENUM_AND_LABEL_STANDARDS.md)).
- The framework does not write to the ERP database; writes go through UI or API ([DATABASE.md](DATABASE.md)).
- Windows development host: `mvn`/`JAVA_HOME` are not on PATH, use `.\mvnw.cmd`; launch long test JVMs outside the AI agent's process tree.
- `@DataSupplier(runInParallel=true)` is incompatible with session reuse; `qaprod` has no DB (`db.available=no`).

## 7. Success criteria
1. An agent can add a UI page, an API endpoint test, a DB validation, a new scenario and a master form from the docs without help from the framework owner.
2. A new create/edit/delete test ships with scenario enum, leveled DB validation, audit check, UI validation, Actual Results and all three data modes ([ai/IMPLEMENTATION_CHECKLIST.md](ai/IMPLEMENTATION_CHECKLIST.md), [ai/VALIDATION_CHECKLIST.md](ai/VALIDATION_CHECKLIST.md)).
3. Mandatory and regression phase suites run per environment from Jenkins with a published report.
4. A failed run can be triaged from `reports/runs/<runId>` alone ([execution/LOGGING_AND_REPORTING.md](execution/LOGGING_AND_REPORTING.md)).

## 8. Current coverage and open gaps
Coverage is tracked in [coverage/AUTOMATION_COVERAGE_MATRIX.md](coverage/AUTOMATION_COVERAGE_MATRIX.md) and [coverage/API_ENDPOINT_COVERAGE.md](coverage/API_ENDPOINT_COVERAGE.md). Known gaps (verified in earlier passes; re-check before relying):
- Vendor `API` data mode is not implemented (`ApiVendorDataSource` throws by design); other masters' API sources `TODO(verify)`.
- No AR Revert test, no standalone Release / Document Adjustment test, no `@Test` caller for `update*Voucher` API methods; PUBLICAPI is authentication only.
- Audit check carries the `AUDIT` feature tag on four General Voucher tests only; no API audit for masters.
- Sub-ledger masters and their UI/audit/Actual Results classes exist but were not run live; the `SubLedger` sheet of `UiStyleBaseline.xlsx` is absent in the env copies checked (`TODO(verify)`).
- Several ExtJS-state-mutating calls remain in page components (see [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md) section 7).

## Source of Truth
`AGENTS.md`, `pom.xml`, `src/main/java/com/gsl`, `src/test/java/com/tests`, `docs/architecture/FRAMEWORK_OVERVIEW.md`, `docs/ai/DECISION_LOG.md`, `docs/coverage/*`, project CLAUDE.md and memory notes.

## Status
Partially Verified (compiled from earlier code/doc reads; not executed).

## Last Reviewed
2026-11-25

## Known Gaps
`SECURITY.md`, `CODE_STYLE.md` and `TESTING.md` are referenced as the core set but were not written by this pass; link targets exist only for `PRD.md`, `ARCHITECTURE.md`, `DATABASE.md`, `DESIGN_SYSTEM.md` (`TODO(verify)` before publishing). No quantified targets (pass-rate, run time) exist in the docs; add them if wanted.
