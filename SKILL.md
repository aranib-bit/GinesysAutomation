# SKILL.md — SeleniumFramework3.141_NEW (quick reference)

Compact overview. Rules: [AGENTS.md](AGENTS.md). Depth: [docs/](docs/). If anything here disagrees with `pom.xml` or the code, the code wins.

## Overview
Enterprise automation framework for the **Ginesys ERP** (ExtJS UI + WebAPI/Finance API). Covers UI, API, DB validation and hybrid tests across **Finance** (General/AP/AR Voucher, Document Adjustment, Approval workflow, Account Class/Group, list-view verification), **Inventory** (group/item/category), **Procurement** (receipts/GRC), with API-driven data backfill (Item→GRC→DC, Service Invoice, ledgers, vendors, TDS, doc schemes, cheque books).

## Tech stack (from pom.xml)
Java 17 · Selenium 4.49.0 · WebDriverManager 6.0.1 · TestNG 7.4.0 · test-data-supplier 2.3.0 · ExtentReports 5.0.8 · RestAssured 5.4.0 (+ json-schema-validator) · Appium java-client 9.2.3 · Apache POI 5.1.0 · ZeroCell 0.5.1 · Owner 1.0.12 · JavaFaker · Lombok 1.18.34 · Jackson · AssertJ · Log4j2 2.20.0 (+ Disruptor) · JDBI3 3.49.6 + HikariCP 7.0.2 · PostgreSQL / Oracle / MSSQL drivers · AspectJ 1.9.21 (`LoggingAspect`) · sshj / winrm4j (remote logs) · commons-pool2 · Surefire 3.2.5.

## Layout (`src/main/java/com/gsl`)
`annotations` (`@FrameworkAnnotation`, `@TestCaseId`, `@ApiFlow`, …) · `aspects` · `config` (Owner interfaces, `EnvResolver`, `Secrets`) · `driver` (`Driver`, `DriverManager`, `SessionPool`, `SessionManager`, `ExecutionContext`, `ViewportEnforcer`, providers) · `pages` (+ `pagecomponent`, `enums`, `Common`) · `flow` (shared save/edit/adjustment steps) · `popup` · `extjs` · `utils` (`Selenium/`, `NavigationUtils`, `dataprovider/` suppliers + sources, `Faker`, `io`) · `testdata` (`UserPool`, DTOs) · `api` (`core`, `client`, `webapi`, `publicapi`, `integration`, `bulk`, `validator`) · `approval` · `database` (`DatabaseManager`, `dao`, `query`, `reservation`, `finance` backfill) · `validation` (`ui`, `snapshot`, `api`, `db`) · `reports` · `diagnostics` · `listeners` · `network` · `remote` · `enums` · `service` · `workflow`.
Tests: `src/test/java/com/tests` (`WebTest`, `WebApiTest`, `Finance/Operations/Vouchers`, `Finance/Setup`, `Inventory`, `Procurement`, `API`, `Validation`, `config`). Resources: `src/test/resources/{config,env/<name>/,api-schemas,har-samples,Finance,Inventory,Procurement}`. Full map: [PROJECT_STRUCTURE](docs/architecture/PROJECT_STRUCTURE.md).

## Running tests (Windows)
```powershell
.\mvnw.cmd clean test -Pgv-mandatory -Denv=clone-staging -Drunmode=local
.\mvnw.cmd clean test -Par-regression-phase1 -Denv=clone-staging -Drunmode=docker_grid -Dheadless=true
.\mvnw.cmd test -Par-api -Denv=staging -Dtestdata.source=API -Dfw.type=API
```
- Profiles swap the TestNG suite (`smoke`, `*-mandatory`, `*-regression-phaseN`, `*-ui`, `ar-api`/`gv-api`, `gv-edit`, …); all take `-Denv`.
- Filters: `-Dfw.module/.subModule/.group/.operation/.scope/.type`, `-Dgv.group|arv.group|apv.group|gv.edit.group`.
- `mvn`/`JAVA_HOME` are not on PATH on the dev machine; use `mvnw.cmd`. Details: [TEST_EXECUTION_GUIDE](docs/execution/TEST_EXECUTION_GUIDE.md).

## Configuration
Owner interfaces (`FrameworkConfig`, `BrowserConfig`, `ApiConfig`, `WaitConfig`, `ReportConfig`, `DataBaseConfig`, …). Precedence: `-D` → `env/<env>/secrets.local.properties` → `env/<env>/<file>.properties` → `config/<file>.properties` → `@DefaultValue`. Environment: `-Denv` → env var → `env.local` → `staging`. Key switches: `testdata.source` (EXCEL/DB/API), `db.available`, `validation.{ui,api,db,audit}.enabled`, `validation.api.level`. See [CONFIGURATION_AND_ENVIRONMENTS](docs/execution/CONFIGURATION_AND_ENVIRONMENTS.md).

## Driver & session
`DriverManager` keeps ThreadLocal drivers; tests extend `WebTest`, which borrows a pooled session (`SessionPool`) bound to a `UserPool` user. Login via `SessionManager.ensureLoggedIn(...)`; never log out directly. Viewport fixed to 1366x768 through `ViewportEnforcer`. See [UI_AUTOMATION_ARCHITECTURE](docs/ui/UI_AUTOMATION_ARCHITECTURE.md).

## UI pattern
No `PageFactory`. Facade pages (`GeneralVoucherAdd`, `…ListPage`) compose components; voucher bases `VoucherListPageBase`, `VoucherMainGridBase`, `VoucherFooterBase`. Locators = `private static final By` in a nested `Loc` class, XPath anchored on label text. UI labels live in enums (`CommonButton`, `PaymentInfoLabel`, …). Navigate with `NavigationUtils.navigateTo…SideMenu(home, MainMenuType, XxxMenuType, Page.class)`. Interact via `SeleniumUtils`/`ActionUtils`/`WaitUtils` with a `WaitType`. Steps are reported with `StepExecutor.step(...)`. Guides: [LOCATOR_CREATION_GUIDE](docs/ui/LOCATOR_CREATION_GUIDE.md), [ENUM_AND_LABEL_STANDARDS](docs/ui/ENUM_AND_LABEL_STANDARDS.md).

## API pattern
`WebApiEndpoints` → `*RequestFactory` → `*ApiClient` (extends `ApiClient`) → service/`*DataSetup`. Auth: WEBAPI token login via `WebApiSessionClient`; PUBLICAPI OAuth2 client credentials (auth only today). POJO bodies, schema validation in `api-schemas/`. See [API_AUTOMATION_ARCHITECTURE](docs/api/API_AUTOMATION_ARCHITECTURE.md).

## Test data
`@DataSupplier` classes `Merged*DataSupplier` choose a `TestDataSource` (Excel / DB / API) per `testdata.source` and test method name. Excel via ZeroCell (paths in `exceldata.properties`, per-env `data/`). DB is read-only; shortfalls are backfilled via API; documents are protected by `DocumentReservationRegistry`/`DataClaims`. See [TEST_DATA_ARCHITECTURE](docs/data/TEST_DATA_ARCHITECTURE.md).

## Reporting
Extent Spark report per run in `reports/runs/<runId>/` (`index.html`, `summary.html`, `Voucher_Coverage_Results.xlsx`, `logs.zip`); `reports/latest/` mirrors it. Logs: `framework.log`, `business.log`, `ui-actions.log`, `db-validation.log`, `diagnostics.log`, `trace.log`. See [LOGGING_AND_REPORTING](docs/execution/LOGGING_AND_REPORTING.md).

## Adding things
- **New test / screen from scratch:** [NEW_TEST_FROM_SCRATCH_GUIDE](docs/ai/NEW_TEST_FROM_SCRATCH_GUIDE.md).
- **Central field utilities (parametrised; new kind of filling = create centrally first; common fields like Owner Site/Cash-Bank application-wide):** [CENTRAL_FIELD_UTILITY_PLAN](docs/ui/CENTRAL_FIELD_UTILITY_PLAN.md).
- **Fixed dropdowns = enum with label + short DB code, live list compared with the enum (drift notified), saved DB code asserted:** [DROPDOWN_OPTION_CONTRACT_GUIDE](docs/ui/DROPDOWN_OPTION_CONTRACT_GUIDE.md).
- **Core documents:** [PRD](docs/PRD.md), [ARCHITECTURE](docs/ARCHITECTURE.md), [DESIGN_SYSTEM](docs/DESIGN_SYSTEM.md), [DATABASE](docs/DATABASE.md), [SECURITY](docs/SECURITY.md), [CODE_STYLE](docs/CODE_STYLE.md), [TESTING](docs/TESTING.md).
- **Native UI only (no ExtJS state-driving calls; JS only for passive waits/reads):** [PAGE_COMPONENT_OBJECT_GUIDE](docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md) 4a, new-test guide Step 4.
- **Tabbed form page components (tabs per form, form-specific fields):** [PAGE_COMPONENT_OBJECT_GUIDE](docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md). **All three data modes (EXCEL/DB/API) mandatory, no silent fallback:** new-test guide Step 6c.
- **DB validation details:** names in brackets via DAO/enum, save time stamped before Save, `db.creation.tolerance` from config: [DATABASE_GUIDELINES](docs/data/DATABASE_GUIDELINES.md) 8.1a-8.1b.
- **Add a check/field to an existing feature or test (audit, Actual Results, UI validation):** [EXTEND_EXISTING_TEST_GUIDE](docs/ai/EXTEND_EXISTING_TEST_GUIDE.md).
- **Audit check for a new voucher test (required; sub-ledger masters have the generalised check, other masters none):** `ExpectedChangeSet` + snapshot validation + `AuditStateSummary` + `API Audit Validation`, tag `AppFeature.AUDIT`: [AUDIT_CHECK_GUIDE](docs/ai/AUDIT_CHECK_GUIDE.md).
- **Actual Results for a new test (required):** seed `ActualResultsHolder`, deposit before asserting, register/extend a `DomainReporter` for the test's DTO: [ACTUAL_RESULTS_GUIDE](docs/ai/ACTUAL_RESULTS_GUIDE.md).
- **Test method:** extend `WebTest`; `@FrameworkAnnotation(value, module, subModule, operation, scopes, type, platform, …)` + `@TestCaseId` + `@Test(dataProvider=…, dataProviderClass=Merged…Supplier.class)`; login with `SessionManager`; finish with soft-assert finalisation.
- **Page / component:** see [NEW_PAGE_IMPLEMENTATION_EXAMPLE](docs/examples/NEW_PAGE_IMPLEMENTATION_EXAMPLE.md). **API endpoint:** [NEW_API_ENDPOINT_EXAMPLE](docs/examples/NEW_API_ENDPOINT_EXAMPLE.md).
- Register new suites/profiles in `pom.xml`, the `Jenkinsfile` `allowedProfiles()`, and `docs/jenkins-profiles.md`.

## Conventions
TestNG (not JUnit) · Lombok · Page Object Model without PageFactory · everything through `SeleniumUtils` · labels in enums · external test data (Excel/JSON), no hardcoded values or paths · generic vs domain utility layering ([utility-layering](docs/conventions/utility-layering.md)) · no timeout-raising to hide flakes · re-run only failed scenarios to verify fixes.

## Source of Truth
`pom.xml`, `src/`, `Jenkinsfile`, `docs/`.

## Status
Rewritten 2026-11-19 from verified exploration (replaces the pre-Finance snapshot).

## Last Reviewed
2026-11-19

## Known Gaps
Not executed; links depend on the docs generated alongside this file.
