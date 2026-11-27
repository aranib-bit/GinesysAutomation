# UI Automation Architecture

How the Selenium layer of the GINESYS ERP framework is built. Read together with [FRAMEWORK_OVERVIEW](../architecture/FRAMEWORK_OVERVIEW.md), [PROJECT_STRUCTURE](../architecture/PROJECT_STRUCTURE.md) and the root [AGENTS.md](../../AGENTS.md).

## 1. Layers

```mermaid
flowchart TD
    A[TestNG test - com.tests.* extends WebTest] --> B[Flow steps - com.gsl.flow]
    A --> N[NavigationUtils]
    N --> H[HomePage / TopModuleMenuComponent]
    H --> M[Module home page + side menu]
    M --> L[ListPage - VoucherListPageBase subclass]
    L --> AD[Add/Edit facade page - e.g. GeneralVoucherAdd]
    AD --> C[Page components - DocumentInformation, MainGrid, Footer, Popups]
    C --> U[SeleniumUtils / ActionUtils / WaitUtils / ExtJsUtils / JavascriptExecutorUtils]
    U --> D[DriverManager ThreadLocal WebDriver]
    D --> S[SessionPool / SessionManager / UserPool]
    C --> P[PopupHandler / PopupMonitor]
    A --> V[Validation: VoucherUiValidationStage, snapshot diff, DB validators]
```

| Layer | Package | Responsibility |
|---|---|---|
| Test | `com.tests.<Module>...` | Declarative scenario: login, navigate, execute scenario type, assert |
| Flow | `com.gsl.flow...` | Reusable steps (`VoucherSaveFlowSteps`, `VoucherEditFlowSteps`, `AdjustmentFlowSteps`, `PostSaveDialogHandler`) |
| Page / component | `com.gsl.pages`, `com.gsl.pages.pagecomponent` | One class per screen, popup or reusable panel |
| Enums | `com.gsl.pages.enums` | Menus, labels, buttons, columns (see [ENUM_AND_LABEL_STANDARDS](ENUM_AND_LABEL_STANDARDS.md)) |
| Utilities | `com.gsl.utils.Selenium` | `SeleniumUtils`, `ActionUtils`, `WaitUtils`, `ExtJsUtils`, `JavascriptExecutorUtils`, `XpathUtils` |
| Driver/session | `com.gsl.driver` | `Driver`, `DriverManager`, `SessionPool`, `SessionManager`, `ExecutionContext`, `RecoveryManager`, `HealthChecker` |
| Popups | `com.gsl.popup` | Unexpected-popup detection (`PopupHandler`, `PopupMonitor`) |

## 2. Driver and session lifecycle
- `DriverManager` holds `ThreadLocal<WebDriver>` per platform plus the current UI/API user. `setDriver` wraps the driver in an `EventFiringDecorator` with `HeartbeatListener` (feeds `UserPool` starvation detection).
- `Driver.initDriver()` picks `RunMode`/`Browser`, calls `MasterDriverFactory.create`, runs `ViewportEnforcer` **before** navigating (ExtJS decides layout at boot), then opens the app URL.
- `WebTest.setUp` normally calls `SessionPool.borrow(label)`; `tearDown` returns the session. Capacity equals the number of UI users in `UsersList.xlsx` minus `datafallback.userPool.backfillHeadroom`.
- `SessionManager.ensureLoggedIn(UserCredential)` returns the cached `HomePage` if `ExecutionContext.isLoggedIn()` and `HealthChecker` says the browser is alive; otherwise it logs in via `LoginPage`.
- **Never call `HomePage.logoutFromApplication()` directly.** Use `SessionManager`; direct calls once left stale navigation caches and leaked `UserPool` users (AP/AR pool-starvation incident).
- Viewport is config-driven 1366x768 for local, Docker and grid (`browser.window.width/height`). Driver does not call an unconditional `maximize()`.
- Design background: [Login-Once-Per-Module-Design](../Login-Once-Per-Module-Design.md).

## 3. Navigation
`NavigationUtils.navigateToFinanceSideMenu(HomePage, MainMenuType, OperationsMenuType, Class<T> expectedPage)` (and `...FinanceSetup...`, `...Inventory...`, `...Procurement...`) clears splash/loading mask, re-verifies cached module/sub-menu against the live DOM, clicks the side menu, then calls `VerifiablePage.waitUntilVerified` and records `ExecutionContext.setCurrentPage`. Hierarchy: `HomePage.getTopModuleMenuComponent()` -> `navigateToModule(MainModuleType)` -> module home -> sub-menu enum (`MainMenuType`) -> side menu enum (`OperationsMenuType implements ISubModule`) -> page.

## 4. Page structure
- No `BasePage`, no `PageFactory`, no `@FindBy`. Pages are plain classes; locators are `private static final By` (or `String.format` templates) in a nested `Loc` class.
- Facade pages (`ArVoucherAdd`, `ApVoucherAdd`, `GeneralVoucherAdd`) compose components and return `this` for chaining.
- Voucher bases (CRTP/template method): `VoucherListPageBase<TGridHeader,TGrid,TFooter,TAddPage,TSelf>`, `VoucherMainGridBase`, `VoucherFooterBase`, `VoucherDocumentInformationBase`, `VoucherSubLedgerInformationBase`, `GridColumnMenu` (static utility over `IVoucherListColumn`). See [UI_COMPONENTS_GUIDE](UI_COMPONENTS_GUIDE.md).
- `VerifiablePage` confirms the right page is open from a live DOM signal (page header or window title).

## 5. Popups
1. **Application popups** as page objects: `SelectDocumentPopup`, `DocumentPopup`, `AllocateSitesPopup`, `ReferenceSiteWiseFIFOPopup`, `AdjustmentEntry`, the abstract `PaymentInformationPopup` (subclasses per domain), `DocumentMessageBox`.
2. **Unexpected popups**: `PopupHandler.detectPopup()` (FluentWait on the ExtJS message box, classify via `PopupType`, auto-dismiss non-CONFIRM) and `PopupMonitor.checkAfterAction` hooked into `SeleniumUtils`, `ActionUtils`, `JavascriptExecutorUtils`, `WaitUtils`.
3. **Parent-aware**: locators of a popup must be scoped to its own window (e.g. Save button scoped by the open Add/Edit window title) so a popup over a parent form never clicks the parent's control.

## 6. Failure handling
Failures build a bundle through `FailureBundleOrchestrator` (action trail, HTML capture, active popup, wait analysis, root-cause category) and a screenshot (`ScreenshotUtils`, `report.screenshots.mode`). See [LOGGING_AND_REPORTING](../execution/LOGGING_AND_REPORTING.md). Policy: **capture diagnostics on a flake; never raise a timeout to silence it**.

## 7. Rules that bind every UI change
- Drive page objects with native Selenium `Actions`/DOM xpaths. Avoid `Ext.WindowManager`, `plugin.startEdit`, `Ext.ComponentQuery` to mutate state (they are read-only helpers in `JavascriptExecutorUtils` only).
- No `Thread.sleep` in new code (61 legacy occurrences exist; do not copy them).
- No hardcoded values in code that belong in Excel/config; no hardcoded absolute paths.
- Generic mechanics vs domain logic: [utility-layering](../conventions/utility-layering.md).

## Source of Truth
`com.gsl.driver.*`, `com.gsl.utils.NavigationUtils`, `com.gsl.utils.Selenium.*`, `com.gsl.pages.*`, `com.gsl.popup.*`, `com.tests.WebTest`, `docs/Login-Once-Per-Module-Design.md`.

## Status
Partially Verified (derived from exploration of 2026-11-19; class names verified, behaviours summarised from Javadoc).

## Last Reviewed
2026-11-19

## Known Gaps
- `//TODO-` placeholder locators remain in `VoucherMainGridBase` (`EDIT_ICON`, `UNPOST_BUTTON`, `CONFIRM_RELEASE`).
- Pageheader-toolbar timeout after side-menu clicks is an open, unresolved issue (diagnostics added in `NavigationUtils.verifyAndRecordPage`).
- TODO(verify): exact `WebTest` legacy branch for test methods with a `UserCredential` parameter.
