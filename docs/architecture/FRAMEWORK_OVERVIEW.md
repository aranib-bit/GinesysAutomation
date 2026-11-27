# Framework Overview

Entry point for understanding the framework. Read `../../AGENTS.md` first, then this file.

## 1. Purpose
Enterprise Selenium + API test automation for the **GINESYS ERP** web application (ExtJS front end). Active automation is concentrated in **Finance** (General Voucher, AP Voucher, AR Voucher, Document Adjustment, Approval workflow, Setup). Smaller coverage exists for Inventory (Group/Item/Category creation), Procurement (Receipts/GRC) and Admin navigation. There is no POS automation.

## 2. Supported automation types
| Type | Where | Notes |
|---|---|---|
| UI (Selenium) | `com.tests.*` extending `WebTest` | Page objects in `com.gsl.pages` |
| API (WEBAPI / PUBLICAPI) | `com.tests.API`, `com.gsl.api.*` | WEBAPI = token login via `UserPool`; PUBLICAPI = OAuth2 client credentials, auth only today |
| DB validation | `com.gsl.validation.db`, `com.gsl.database` | Read-only JDBI; switchable by `db.available` |
| Hybrid | UI test + API fixture + DB/snapshot validation | e.g. `EditGeneralVoucher` |
| Mobile | `MobileTest`, `mobile.*` keys | Placeholder only |

## 3. Technology stack (source: `pom.xml`, which wins over `SKILL.md`)
Java 17, Maven (use `mvnw.cmd`), Selenium 4.49.0, WebDriverManager 6.0.1, TestNG 7.4.0, ExtentReports 5.0.8, AssertJ 3.24.2, RestAssured 5.4.0 (+ json-schema-validator 1.5.6, networknt schema validator), Appium java-client 9.2.3, Apache POI 5.1.0, ZeroCell 0.5.1, test-data-supplier 2.3.0, Owner 1.0.12, JavaFaker 1.0.2, Lombok 1.18.34, Jackson 2.17.2, Log4j2 2.20.0 (+ LMAX Disruptor), JDBI3 3.49.6, HikariCP 7.0.2, PostgreSQL / Oracle (ojdbc11) / MSSQL drivers, AspectJ 1.9.21, sshj 0.38.0, winrm4j 0.12.3, commons-pool2. Surefire 3.2.5 with `testFailureIgnore=true`.

## 4. Architectural layers
```mermaid
flowchart TD
    A[TestNG suite XML / Maven profile] --> L[Listeners: RetryAnnotationTransformer, TestListener, SuiteDataLoader, AnnotationMethodInterceptor]
    L --> B[Test layer: com.tests.* extends WebTest / WebApiTest]
    B --> DP[Data suppliers: Merged*DataSupplier]
    DP --> DS[TestDataSource: Excel / DB / API]
    B --> C[Flow layer: com.gsl.flow, StepExecutor]
    C --> D[UI layer: pages + pagecomponent + popup]
    C --> E[API layer: services + clients + factories]
    C --> V[Validation: db, snapshot, api, ui]
    D --> G[Selenium utilities: SeleniumUtils, WaitUtils, ExtJsUtils, JavascriptExecutorUtils]
    G --> DM[Driver layer: SessionPool, SessionManager, DriverManager]
    E --> H[ApiClient / WebApiSessionClient]
    DS --> I[(Database via JDBI + Hikari)]
    V --> I
    DM --> J[ERP application]
    H --> J
    B --> K[Reporting: ReportLogger, ExtentReport, diagnostics]
```

## 5. Test execution lifecycle
1. `mvn` (via `mvnw.cmd`) selects a **profile** which selects a **suite XML**; `-Denv=<name>` selects the environment folder.
2. `TestListener.onStart(ISuite)` marks the log offset, begins coverage, initialises ExtentReports and runs `PreSuiteHealthCheck`.
3. `SuiteDataLoader` (only when `testdata.source=DB`) pre-loads DB id queues and validates `UserPool` capacity.
4. `AnnotationMethodInterceptor` filters methods using `@FrameworkAnnotation` and `-Dfw.*` properties (API tests are excluded unless asked for).
5. `WebTest.@BeforeMethod` normally borrows a pooled browser session (`SessionPool.borrow`), binding driver, user and `ExecutionContext`.
6. The test logs in via `SessionManager.ensureLoggedIn(...)`, navigates with `NavigationUtils`, drives pages and validates.
7. `WebTest.@AfterMethod` returns the session. `TestListener.onFinish` writes coverage workbook, `environment.json`, `summary.html`, flushes Extent and archives logs.

## 6. Test-data lifecycle
See `../data/TEST_DATA_ARCHITECTURE.md` and `../data/TEST_DATA_LIFECYCLE.md`. Short form: supplier emits thin rows → lazy loader resolves live data (Excel / DB / API) → documents are claimed (`DocumentReservationRegistry`, `DataClaims`) → shortfalls are back-filled through API → claims released in teardown.

## 7. Reporting lifecycle
Run folder `reports/runs/<runId>/` (`runId = yyyyMMdd_HHmmss`) holds `index.html`, `summary.html`, `Voucher_Coverage_Results.xlsx`, `environment.json`, `logs.zip`, `screenshots/`, `snapshots/`, `live/run_delta.ndjson`. `reports/latest/` is republished on each flush. See `../execution/LOGGING_AND_REPORTING.md`.

## 8. Environment handling
`EnvResolver`: `-Denv` → OS env var `env` → `env.local` file → default `staging`. Folder `src/test/resources/env/<name>/` holds properties and the Excel set. Secrets come from `Secrets` (`-D`, env var, or `secrets.local.properties`). Runnable folders today: `staging`, `clone-staging`, `qaprod`, `feature-01..08`. See `../execution/CONFIGURATION_AND_ENVIRONMENTS.md`.

## 9. Parallel execution
Suites mostly use `parallel="none"` at suite level and `parallel="methods"` per `<test>`, with `data-provider-thread-count` at suite level. Per-thread state lives in `ThreadLocal`s (`DriverManager`, `ExecutionContext`, `DbQueryBuffer`, `UiStyleScope`). `@DataSupplier(runInParallel=true)` is incompatible with session reuse unless `SessionPool` accounts for it (see `DECISION_LOG`). Launch test JVMs outside Claude's process tree (WMI) on this machine.

## 10. Extension principles
- Reuse the existing base classes, `Loc` locator classes, enums, `StepExecutor` steps.
- Generic mechanics vs domain logic: `../conventions/utility-layering.md`.
- No duplication: `../conventions/no-duplication.md`.
- UI labels in enums, not Excel (`../ui/ENUM_AND_LABEL_STANDARDS.md`).
- Never raise timeouts to hide a flake; capture diagnostics and fix the cause.
- Keep **data source** (`testdata.source`), **run mode** (UI / WEBAPI / PUBLICAPI) and **validation switches** independent.

## Source of Truth
`pom.xml`, `src/main/java/com/gsl/listeners/*`, `src/test/java/com/tests/WebTest.java`, `src/main/java/com/gsl/config/EnvResolver.java`, `graphify-out/GRAPH_REPORT.md` (commit 3e6421f1, 2026-11-03).

## Status
Partially Verified (lifecycle from code reading; not re-run live).

## Last Reviewed
2026-11-19

## Known Gaps
- Mobile/Appium path not explored. PUBLICAPI has no business endpoints.
- `SKILL.md` stack table is stale; rewrite pending in a separate task.
