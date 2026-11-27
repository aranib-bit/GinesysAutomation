# Project Structure

Real layout of `SeleniumFramework3.141_NEW` (artifact `org.example:SeleniumFramework:1.0-SNAPSHOT`). Main code is under `src/main/java/com/gsl`; **tests are under `src/test/java/com/tests`** (not `com/gsl`).

## 1. Repository root
| Item | Purpose |
|---|---|
| `pom.xml` | Dependencies, ~38 profiles (each swaps `suiteXmlFile`), surefire `argLine` |
| `testng*.xml` (~45) | Suite files; all register the 4 listeners |
| `Jenkinsfile`, `Dockerfile`, `docker/docker-compose.selenium-grid.yml` | CI pipeline and Selenium Grid |
| `mvnw`, `mvnw.cmd`, `.mvn/` | Maven wrapper (`mvn`/`JAVA_HOME` are not on PATH on the dev machine) |
| `env.local` | Gitignored; `env=<name>` default environment |
| `docs/` | Documentation (this set plus `conventions/`, `approval/`, `handover/`) |
| `performance/k6/` | k6 load scripts (merged); `api.bulk` provisioners call them |
| `reports/`, `logs/`, `target/`, `test-output/`, `finance/`, `live/`, `index_*.html` | Generated output; do not edit or document as source |
| `graphify-out/` | Knowledge-graph report of the code base |
| `SKILL.md` | Quick reference (being rewritten) |

## 2. `src/main/java/com/gsl` packages
| Package | Responsibility | Typical change |
|---|---|---|
| `annotations` | `FrameworkAnnotation`, `TestCaseId`, `ApiFlow`, `LogStep`, `AuditTrace`, `FrameworkValidation`, `InvocationEnabled` | New metadata field |
| `aspects` | `LoggingAspect`, `AuditLoggingAspect`, `DataLoadScope` (AspectJ, woven by `-javaagent`) | Rarely |
| `config` (+`converter`) | Owner interfaces `FrameworkConfig`, `BrowserConfig`, `ApiConfig`, `WaitConfig`, `ExcelDataConfig`, `ReportConfig`, ...; `ConfigFactory`, `EnvResolver`, `Secrets`, `EnvExcelPathConverter` | Add a property / path key |
| `driver` (+`manager`,`provider`,`viewport`) | `Driver`, `DriverManager`, `SessionPool`, `SessionManager`, `ExecutionContext`, `RecoveryManager`, `HealthChecker`, `ViewportEnforcer` | Session behaviour |
| `pages` | `LoginPage`, `HomePage`, `DashboardFactory`, `VerifiablePage`; action pages under `Finance/`, `Inventory/`, `Procurement/`, `Common/` | New page |
| `pages/pagecomponent` | `TopModuleMenuComponent`, module home pages, side/top menu components, Finance voucher bases, tab components | New component |
| `pages/enums` | Menu enums (`MainMenuType`, `OperationsMenuType`, `SetupMenuType`), `CommonButton`, label enums, list-column enums | New label/menu |
| `flow` | `VoucherSaveFlowSteps`, `VoucherEditFlowSteps`, `AdjustmentFlowSteps`, `DocumentAdjustmentFlow`, `PostSaveDialogHandler`, `VoucherSaveCtx` | New reusable step |
| `popup` | `PopupHandler`, `PopupMonitor`, `AppPopupLocators`, `PopupResult`, `PopupReporter` | Popup type |
| `extjs` | `UiFrameworkAdapter` + ExtJS/React/Angular adapters (diagnostics) | Rarely |
| `utils/Selenium` | `SeleniumUtils`, `SeleniumActions`, `ActionUtils`, `WaitUtils`, `JavascriptExecutorUtils`, `ExtJsUtils`, `ExtJsTreeUtils`, `XpathUtils`, `ScreenshotUtils` | Generic mechanics only |
| `utils` (other) | `NavigationUtils`, `Log`, `TestContextManager`, `Faker`, `cheque`, `io`, `list`, `payment`, `ui` | Utility |
| `utils/dataprovider` | `Merged*DataSupplier`, `fixture/*` (scenario enums, `*FixtureFactory`, `CoverageCatalog`), `source/*` (`TestDataSource`, Excel/Db/Api sources) | New data supplier |
| `testdata` | `UserPool`, `UserCredential`, `UserCredentialLoader`, row POJOs, `dto/Merged*Data` | New POJO |
| `converter` | Excel string → enum converters | New enum column |
| `validation` | `ui`, `snapshot`, `api`, `db/finance` | New validator |
| `database` | `DatabaseManager`, `DbAvailability`, `DocumentReservationRegistry`, `DocumentSelector`, `DataAvailabilityGuard`, `DataSourceRouter`, `dao/{adm,finance,inventory}`, `query`, `reservation` | New DAO query |
| `model` | Table-mapped POJOs (`model/finance`, `model/adm`, `model/inventory`) | New table model |
| `api` | `core`, `client`, `model`, `validator`, `bulk`, `integration`, `webapi` (endpoints, factory, client, constants), `publicapi` | New endpoint |
| `service` | Workflow services (`ApVoucherService`, `GeneralVoucherService`, `party/*`, ...) | New service |
| `approval`, `workflow/approval` | Approval-workflow engine and orchestrator (AP only) | See module doc |
| `reports` | `ReportLogger`, `ExtentReport`, `ExtentManager`, `StepExecutor`, `SummaryReportBuilder`, `LogArchiver` | Report node |
| `diagnostics` (+`section`) | `FailureBundleOrchestrator`, `RootCauseClassifier` | New category |
| `listeners` | `TestListener`, `SuiteDataLoader`, `AnnotationMethodInterceptor`, `RetryAnalyzer`, `RetryAnnotationTransformer`, `SuiteCircuitBreaker`, `ApiParallelismListener` | Rarely |
| `execution` | `selection/TestSelectionEngine`, config, manifest writer | New filter |
| `enums` | Domain enums (`VoucherDomain`, `RunMode`, `WaitType`, `LogCategory`, `TestEnvironment`, `SubModuleResolver`, `ISubModule`) | New enum |
| `network`, `browser`, `remote` | CDP/HAR capture, JS error capture, SSH/WinRM log fetch | Diagnostics |
| `concurrent`, `transactions`, `constants`, `exceptions` | Support | - |

## 3. `src/test/java/com/tests`
`WebTest`, `WebApiTest`, `PublicApiTest`, `BaseTest`, `MobileTest`, deprecated `TestBase`. UI tests under `Finance/Operations/Vouchers`, `Finance/Setup`, `Inventory/Product_Definition`, `Procurement/Operations`; `API/` (mostly API and unit tests), `Validation/`, `config/`.

## 4. `src/test/resources`
`config/*.properties` (defaults), `env/<name>/` (overrides + `data/` Excel set), `api-schemas/`, `har-samples/`. Excel workbooks that tests read live in `env/<name>/data/` (see `../data/TEST_DATA_ARCHITECTURE.md`); `Finance/ApVoucher - Copy.xlsx` is a stray copy.

## Source of Truth
`pom.xml`, package tree under `src/main/java/com/gsl`, `graphify-out/GRAPH_REPORT.md`.

## Status
Partially Verified

## Last Reviewed
2026-11-19

## Known Gaps
- Per-package file counts omitted (they drift). `pages/Procurement/*` and Admin pages were only skimmed.
- Stray generated files at repo root should be gitignored or removed (owner decision).
