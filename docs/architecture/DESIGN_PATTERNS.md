# Design Patterns In Use

Only patterns present in the code are listed. For each: purpose, examples, extension rule, and what not to introduce.

## 1. Page Object with nested `Loc` classes (no PageFactory)
- **Purpose:** keep locators with the page that owns them. ~384 `By.xpath`, a few `By.id`/`By.name`, **no CSS selectors, no `@FindBy`/`PageFactory`**.
- **Examples:** `SelectDocumentPopup.Loc`, `AccountGroupListPage` (`private static final By` fields), `DocumentMessageBox`.
- **Rule:** new locators go in the owning class's `Loc`/constants; shared button/label text goes in an enum. See `../ui/LOCATOR_CREATION_GUIDE.md`.
- **Do not:** introduce `PageFactory`, absolute xpath, dynamic ExtJS ids.

## 2. Facade + composition for page tabs
`GeneralVoucherAdd`, `ApVoucherAdd`, `ArVoucherAdd`, `ItemAdd` compose tab components (`ItemAddGeneral`, `ItemAddPricing`, `GeneralVoucherDocumentInformation`, ...) and return `this` for fluent chaining.

## 3. Template method + CRTP generics (voucher family)
`VoucherListPageBase<TGridHeader,TGrid,TFooter,TAddPage,TSelf>`, `VoucherMainGridBase`, `VoucherFooterBase`, `VoucherDocumentInformationBase`, abstract `PaymentInformationPopup` (subclasses `Ap/Ar/Gv...PaymentInformationPopup`). **Rule:** a new voucher-like screen extends the bases and supplies `newAddPage()` / `allColumns()`.

## 4. Factory / registry
`MasterDriverFactory`, `LocalDriverFactory`, `RemoteDriverFactory`, `ExecutionProviderRegistry`, `ViewportPinnerFactory`, `DashboardFactory`, `UiFrameworkAdapterFactory`, `ConfigFactory`, `NetworkServiceFactory`, `FrontendDiagnosticsInjectorFactory`, `*FixtureFactory`, `PostSaveDialogHandler.forDomain(domain)`, `SubModuleResolver.REGISTRY` (register a new `*MenuType` enum there).

## 5. Strategy
`ApiAuthStrategy` (`WebApiTokenAuthStrategy`, `PublicApiOAuth2Strategy`), `ComparisonStrategy`/`RowMatchStrategy` (snapshot diff), `DocumentSearchStrategy`, `ChequeNumberStrategy`, `TestDataSource<T>` (Excel/Db/Api), `BackfillStrategy` implementations, `VoucherScenarioType<D,P,R>` scenario enums that pair a data loader with `execute(data, page)` (see section 13).

## 6. Builders and value types
Lombok `@Builder` (~236 files), `@Value`, `@Getter`; records for `UserCredential`. Merged DTOs (`MergedFinanceGeneralVoucherData`, `MergedInventoryItemData`) aggregate sheet POJOs.

## 7. Context / ThreadLocal state
`DriverManager` (driver, UI user, API user), `ExecutionContext` (login, module, page, recovery level), `VoucherSaveCtx`, `DocumentContext`, `UiStyleScope`, `DbQueryBuffer`, `TestContextManager`. **Rule:** never share mutable static state between tests; use these.

## 8. Pool + listener
`SessionPool` (browser sessions), `UserPool` (credentials), `HeartbeatListener` via `EventFiringDecorator`, TestNG listeners `TestListener`, `SuiteDataLoader`, `AnnotationMethodInterceptor`, `RetryAnalyzer`, `SuiteCircuitBreaker`.

## 9. AOP
`LoggingAspect` weaves every method in `com.gsl` / `com.tests` (excludes reports, testdata, listeners) and writes the call tree to `trace.log`; `AuditLoggingAspect`. Requires the `-javaagent:` aspectjweaver argument in `test.jvm.args`.

## 10. Report steps
`StepExecutor.step(name, action)` / `call` / `group` / `stepUnder` creates a collapsible Extent node. **Step names are the report contract** - do not rename casually.

## 11. Two-phase data loading
`@DataSupplier` emits thin placeholder rows; `*LazyLoader.loadFreshForScenario` resolves live data after login (the DB/API read needs the page context or a claimed document).

## 12. Annotations as metadata
`@FrameworkAnnotation(value, module, subModule, operation(s), features, scopes, listChecks, type, platform, speeds)` + `@TestCaseId("FIN-GV-ADD-COMBO")` + `@ApiFlow`. `TestSelectionEngine` filters with `-Dfw.*`.

## 13. Scenario enum + two BiPredicate layers + template loader (one pattern)
- **Purpose:** in DB mode there is no Excel row; the enum constant **is** the test case. Contract `VoucherScenarioType<D,P,R>` (`loadData(refs)`, `execute(data, page)`) in `utils/dataprovider/fixture/finance`; implementations `GeneralVoucherScenarioType`, `ArVoucherScenarioType`, `ApVoucherScenarioType`.
- **Each constant** = template loader (`Function<Refs, Dto>`, e.g. `ArVoucherTemplateLoader::docNoAdjustmentTemplate`) + behaviour supplier.
- **Layer A - behaviour:** `Supplier<BiPredicate<Dto, AddPage>>` in `*PredicateFactory` (`ArVoucherPredicateFactory.POSITIVE_CREATE_BEHAVIOR`, `NEGATIVE_FORM_VALIDATION_BEHAVIOR`, ...). True = saved, or the expected validation error was confirmed. The Supplier wrapper keeps evaluation lazy for parallel runs.
- **Layer B - selection:** `BiPredicate<Scenario, String methodName> SHOULD_RUN` in `utils/dataprovider/fixture/*FixtureFactory` (`ArVoucherFixtureFactory`, `ApVoucherFixtureFactory`, `GeneralVoucherFixtureFactory`, `VendorFixtureFactory` in `fixture/master`); `scenariosFor(method)` filters by it. **Caveat:** only `ArVoucherFixtureFactory` ends with `default -> true` (runs unlisted scenarios under every method); `ApVoucherFixtureFactory`, `GeneralVoucherFixtureFactory` and `VendorFixtureFactory` end with `default -> false` (an unlisted scenario never runs). List every method explicitly either way.
- **Extension rule (new scenario):** enum constant -> template loader -> reuse/add a behaviour in the `*PredicateFactory` -> `SHOULD_RUN` case -> `CoverageCatalog` row + `*ExecutionGroup` tier -> live refs/data source -> test method -> docs/suite. Do not put scenario logic in the test class or the supplier.
- Master/sub-ledger equivalent (`SubLedgerScenarioType`, `VendorScenarioType`, `SubLedgerPredicateFactory`, `VendorFixtureFactory`, `VendorTemplateLoader`, `SubLedgerSaveFlowSteps`): present on disk, uncommitted, not yet reviewed (package `fixture/master`, `flow/master`; not run live), see [SUBLEDGER_REVIEW_AND_REVISED_PLAN](../modules/master/SUBLEDGER_REVIEW_AND_REVISED_PLAN.md) section 4.2. Per-domain enums for Customer/Other/Employee/Channel are still Planned. **Known gap:** `SubLedgerSaveFlowSteps` duplicates `softStep`/`finalizeAsserts` from `VoucherSaveFlowSteps` (see [no-duplication](../conventions/no-duplication.md)).

## 14. Leveled validator
Orchestrator runs numbered levels over shared single-table validators with soft assertions and a context carrying `saveStartTime`; reports via `DatabaseLogger`/`ActualResultsHolder`. Examples: `GeneralVoucherDbValidator`, `ARVoucherDbValidator`. Rule: new screens add levels/validators, not inline asserts in the test. See [DATABASE_GUIDELINES](../data/DATABASE_GUIDELINES.md) section 8.

## 15. Soft step
`VoucherSaveFlowSteps.softStep(ctx, name, Kind, action)` runs a report step that records failure on `VoucherSaveCtx` instead of aborting; `finalizeAsserts` throws one `CombinedValidationError`. Rule: every validation area (UI, DB, snapshot, API) is a soft step so one failure does not hide the others. See [LOGGING_AND_REPORTING](../execution/LOGGING_AND_REPORTING.md) section 3.1.

## Patterns that should not be introduced
- `PageFactory`, Selenium `@FindBy`, JUnit, parallel framework utilities duplicating `SeleniumUtils`.
- `Ext.WindowManager` / `plugin.startEdit` / `ComponentQuery` **state mutation** from tests (use native Actions/DOM; see `../ui/UI_AUTOMATION_ARCHITECTURE.md`).
- Direct `HomePage.logoutFromApplication()` in tests (bypasses `SessionManager`, leaks `UserPool` users).
- Excel-held UI labels; hardcoded environment values or `D:\` paths.

## Source of Truth
`graphify-out/GRAPH_REPORT.md` hyperedges; classes named above.

## Status
Partially Verified (class names Glob-verified).

## Last Reviewed
2026-11-20

## Known Gaps
Legacy tests (`CreateAccountGroup`, `CreateItem`) call `new LoginPage().loginToApplication(...)` directly; newer tests use `SessionManager.ensureLoggedIn` - the preferred form is documented, legacy kept for reference.
