# Dependency Map

Class/package relationships and execution flows, verified by Glob against `src/main/java`. Direction of arrows = "depends on".

## 1. Layer dependencies
```mermaid
flowchart LR
    T[com.tests.*] --> S[utils.dataprovider Merged*DataSupplier]
    T --> N[utils.NavigationUtils]
    T --> F[flow.* VoucherSaveFlowSteps etc.]
    T --> SM[driver.SessionManager]
    S --> SRC[utils.dataprovider.source.* TestDataSource]
    SRC --> DB[database.* DAO / DocumentSelector]
    SRC --> API[api.* clients / integration]
    N --> HP[pages.HomePage / TopModuleMenuComponent]
    F --> PG[pages.* + pagecomponent.*]
    PG --> SU[utils.Selenium.* SeleniumUtils / WaitUtils]
    SU --> DR[driver.DriverManager]
    SU --> PO[popup.PopupMonitor]
    F --> VAL[validation.* db / snapshot / api / ui]
    VAL --> DB
    API --> CORE[api.core ApiClient / WebApiSessionClient]
    CORE --> UP[testdata.UserPool]
    SM --> SP[driver.SessionPool]
    SP --> UP
    T --> REP[reports.ReportLogger / StepExecutor]
```

## 2. Test → flow → UI (voucher create)
`CreateGeneralVoucher` → `MergedFinGeneralVoucherDataSupplier` → `GeneralVoucherLazyLoader` → `NavigationUtils.navigateToFinanceSideMenu` → `GeneralVoucherListPage` (extends `VoucherListPageBase`) → `GeneralVoucherAdd` (facade) → components → `GeneralVoucherPredicateFactory.POSITIVE_CREATE_BEHAVIOR` → `VoucherSaveFlowSteps` → `GeneralVoucherDbValidator`.

## 3. Test → API
`ApVoucherApiTest` → data source → `ApiSessionFactory.createForWebApi()` → `ApiSessionBundle` (15 clients) → `ApVoucherApiClient` (extends `FinanceVoucherLookupClient` → `ApiClient`) → `WebApiEndpoints` + request factory → `validateResponse` → `ApiSchemaValidator` / validators.

## 4. Data flow
Supplier (`@DataSupplier`) → `TestDataSource` (Excel/Db/Api) → `DocumentSelector.selectAtomic` + `DocumentReservationRegistry` / `DataClaims` / `FileClaimStore` → on shortfall `DataAvailabilityGuard.selectOrBackfill` → `DataSourceRouter` → `BackfillStrategy` (WebAPI / PublicAPI / k6 via `K6Runner`).

## 5. Session / login
`WebTest.setUp` → `SessionPool.borrow` → `UserPool.acquireSet1User` → `Driver.initDriver` (`MasterDriverFactory`, `ViewportEnforcer`) → `SessionManager.ensureLoggedIn` → `LoginPage` → `ExecutionContext`. `HealthChecker` and `RecoveryManager` guard reuse. API borrow of browser tokens: `SessionTokens` / `LiveApiSessions`.

## 6. Reporting
`TestListener` → `ExtentReport` / `ExtentManager` → `ReportLogger` + `StepExecutor`; failures → `FailureBundleOrchestrator` + `RootCauseClassifier`; run end → `SummaryReportBuilder`, `RunEnvironmentFile`, `LogArchiver`.

## 7. Shared hubs (high fan-in: change with impact analysis)
From `graphify-out/GRAPH_REPORT.md` (commit 3e6421f1): `MergedFinanceApVoucherData` (158 edges), `ConfigFactory` (153), `MergedFinanceGeneralVoucherData` (138), `ReportLogger` (136), `JavascriptExecutorUtils` (117), `SeleniumUtils` (100), `ApiConfig` (93), `MergedFinanceArVoucherData` (84), `GeneralVoucherExpenseIncomeDetail` (79), `Log` (75). No import cycles detected. Edits to these require `CHANGE_IMPACT_ANALYSIS.md`.

## Source of Truth
Imports in the classes named above; `graphify-out/GRAPH_REPORT.md`.

## Status
Partially Verified (diagrams derived from code reading and graph report; regenerate with `/graphify` after large changes).

## Last Reviewed
2026-11-19

## Known Gaps
Not generated from a live import scan; fan-in numbers are as of the graph build date and may have drifted. `GeneralVoucherLazyLoader` / `GeneralVoucherPredicateFactory` package paths not re-verified here.
