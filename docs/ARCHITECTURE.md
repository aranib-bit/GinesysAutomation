# ARCHITECTURE - one-page overview

Canonical entry for the framework architecture. Detail lives in the linked docs; this page gives the map. Product context: [PRD.md](PRD.md). Rules for agents: [../AGENTS.md](../AGENTS.md).

## 1. Layers
```mermaid
flowchart TD
    T[TestNG test: com.tests.* extends WebTest / WebApiTest] --> F[Flow layer: com.gsl.flow.* steps + StepExecutor]
    T --> DS[Data layer: Merged*DataSupplier + TestDataSource EXCEL/DB/API]
    F --> P[UI layer: pages + pagecomponent + popup]
    F --> A[API layer: api.core / client / webapi / integration]
    F --> V[Validation: validation.db / snapshot / ui / api]
    DS --> DB[(JDBI3 + HikariCP: database.dao / query)]
    DS --> A
    V --> DB
    P --> U[Selenium utilities: SeleniumUtils / ActionUtils / WaitUtils]
    U --> D[Driver: DriverManager / SessionPool / SessionManager]
    D --> ERP[GINESYS ERP UI]
    A --> API[WebAPI / Finance API]
    T -.-> L[Listeners: TestListener, SuiteDataLoader, AnnotationMethodInterceptor, Retry*]
    L --> R[Reporting: ExtentReport, ReportLogger, DomainReporter, ActualResultsLogger]
    CFG[Config: Owner interfaces, EnvResolver, Secrets] -.-> T
```
Package map and responsibilities: [architecture/PROJECT_STRUCTURE.md](architecture/PROJECT_STRUCTURE.md). Class/package dependencies and shared hubs: [architecture/DEPENDENCY_MAP.md](architecture/DEPENDENCY_MAP.md).

## 2. Key runtime flows
| Flow | Summary | Detail |
|---|---|---|
| Login / session | `WebTest.setUp` borrows a pooled session (`SessionPool`) bound to a `UserPool` user; `SessionManager.ensureLoggedIn` logs in once per session; logout only via `SessionManager` | [ui/UI_AUTOMATION_ARCHITECTURE.md](ui/UI_AUTOMATION_ARCHITECTURE.md), [Login-Once-Per-Module-Design.md](Login-Once-Per-Module-Design.md) |
| Data supply | `@DataSupplier` class chooses a `TestDataSource` by `testdata.source` and method name; DB mode emits placeholders resolved after login; claims/reservations and backfill protect shared data | [data/TEST_DATA_ARCHITECTURE.md](data/TEST_DATA_ARCHITECTURE.md), [data/TEST_DATA_LIFECYCLE.md](data/TEST_DATA_LIFECYCLE.md) |
| UI execution | test -> flow steps (`StepExecutor.step`) -> page facade -> section/tab components -> Selenium utilities; navigation through `NavigationUtils` | [ui/UI_COMPONENTS_GUIDE.md](ui/UI_COMPONENTS_GUIDE.md), [ui/PAGE_COMPONENT_OBJECT_GUIDE.md](ui/PAGE_COMPONENT_OBJECT_GUIDE.md) |
| API execution | `WebApiEndpoints` -> request factory -> `*ApiClient` -> service/data setup; token auth via `WebApiSessionClient` | [api/API_AUTOMATION_ARCHITECTURE.md](api/API_AUTOMATION_ARCHITECTURE.md) |
| Validation | soft steps feed one `CombinedValidationError` at `finalizeAsserts` | [data/DATABASE_GUIDELINES.md](data/DATABASE_GUIDELINES.md), [ui/UI_VALIDATION_STANDARDS.md](ui/UI_VALIDATION_STANDARDS.md) |
| Reporting | listeners initialise Extent, steps create nodes, `DomainReporter` flushes Actual Results, run folder under `reports/runs/<runId>` | [execution/LOGGING_AND_REPORTING.md](execution/LOGGING_AND_REPORTING.md) |
| Execution / CI | Maven profile swaps the TestNG suite; `-Denv` selects `env/<name>/`; Jenkins runs profile + Docker Grid per environment | [execution/TEST_EXECUTION_GUIDE.md](execution/TEST_EXECUTION_GUIDE.md), [execution/TESTNG_SUITE_GUIDE.md](execution/TESTNG_SUITE_GUIDE.md), [execution/JENKINS_PIPELINE_GUIDE.md](execution/JENKINS_PIPELINE_GUIDE.md) |

## 3. Cross-cutting concerns
- **Configuration:** Owner interfaces (`FrameworkConfig`, `BrowserConfig`, `ApiConfig`, `WaitConfig`, `ReportConfig`, `FinanceConfig`, ...) with precedence `-D` > `env/<env>/secrets.local.properties` > `env/<env>/<file>.properties` > `config/<file>.properties` > `@DefaultValue`; environment from `EnvResolver` ([execution/CONFIGURATION_AND_ENVIRONMENTS.md](execution/CONFIGURATION_AND_ENVIRONMENTS.md)).
- **Thread-local state:** `DriverManager`, `ExecutionContext`, `ActualResultsHolder`, `UiStyleScope`, `ExtentManager`; deposit data on the test's own thread.
- **AOP logging:** `LoggingAspect` / `AuditLoggingAspect` woven by the AspectJ `-javaagent` in `test.jvm.args`.
- **Native UI interaction:** drive the UI with real clicks/keys; ExtJS JavaScript only for passive waits/reads ([DESIGN_SYSTEM.md](DESIGN_SYSTEM.md)).
- **Data source vs run mode vs validation** are three separate concerns ([data/TEST_DATA_ARCHITECTURE.md](data/TEST_DATA_ARCHITECTURE.md)).
- **Database:** read-only by convention ([DATABASE.md](DATABASE.md)).

## 4. Patterns and decisions
- Patterns in use (page object with nested `Loc`, facade + composition, template/CRTP bases, factories, strategies, builders, scenario enum + predicate layers, leveled validators, soft steps) and the ones not to introduce: [architecture/DESIGN_PATTERNS.md](architecture/DESIGN_PATTERNS.md).
- Decisions that bind future work: [ai/DECISION_LOG.md](ai/DECISION_LOG.md) (numbered rows) and [architecture/ARCHITECTURAL_DECISIONS.md](architecture/ARCHITECTURAL_DECISIONS.md).
- Overview, lifecycles and extension principles: [architecture/FRAMEWORK_OVERVIEW.md](architecture/FRAMEWORK_OVERVIEW.md). Diagram source: `docs/architecture/test-automation-layers.drawio`.

## 5. Known layer violations
A proposal to separate generic mechanics from domain code (not implemented): [architecture/LAYER_SEGREGATION_PLAN.md](architecture/LAYER_SEGREGATION_PLAN.md). Generic classes must not import domain types ([conventions/utility-layering.md](conventions/utility-layering.md)); known exceptions are listed in the guardrails ([conventions/test-quality-guardrails.md](conventions/test-quality-guardrails.md)).

## 6. Where to go next
| I want to... | Read |
|---|---|
| add a new test or screen | [ai/NEW_TEST_FROM_SCRATCH_GUIDE.md](ai/NEW_TEST_FROM_SCRATCH_GUIDE.md) |
| change an existing feature | [ai/EXTEND_EXISTING_TEST_GUIDE.md](ai/EXTEND_EXISTING_TEST_GUIDE.md), [ai/CHANGE_IMPACT_ANALYSIS.md](ai/CHANGE_IMPACT_ANALYSIS.md) |
| understand a module | [modules/finance/FINANCE_MODULE_OVERVIEW.md](modules/finance/FINANCE_MODULE_OVERVIEW.md), [modules/master/MASTER_DATA_OVERVIEW.md](modules/master/MASTER_DATA_OVERVIEW.md) |
| find any doc | [README.md](README.md) |

## Source of Truth
`pom.xml`, `src/main/java/com/gsl/*`, `docs/architecture/*.md`, `docs/ai/DECISION_LOG.md`, `AGENTS.md`.

## Status
Partially Verified (structure from earlier exploration and the existing architecture docs; diagram simplified, not generated from code).

## Last Reviewed
2026-11-25

## Known Gaps
Diagram is hand-drawn and may omit packages (`approval`, `workflow`, `network`, `remote`, `diagnostics`); verify against `PROJECT_STRUCTURE.md`. `LAYER_SEGREGATION_PLAN.md` is a proposal only. The `.drawio` file was not opened.
