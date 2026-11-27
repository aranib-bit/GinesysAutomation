# UI Components Guide

Inventory of reusable UI building blocks. Check here before writing a new class. Locator rules: [LOCATOR_STANDARDS](LOCATOR_STANDARDS.md).

## 1. Voucher component bases (`com.gsl.pages.pagecomponent.Finance.Operations.Common`)
| Class | Responsibility | Reuse guidance |
|---|---|---|
| `VoucherListPageBase<TGridHeader,TGrid,TFooter,TAddPage,TSelf>` | List page: `clickAdd`, `clickEditFromActions`, `doubleClickToEdit(Fast)`, `searchByVoucherNo`, `clickDeleteForVoucher`, `confirmDelete`, `clickUnpost`, `clickActions`, `clearFilterAndRefreshList()` | Subclass supplies `newAddPage()`. `GeneralVoucherListPage`, AR and AP list pages follow it |
| `VoucherMainGridBase` | Grid actions per document: checkbox, edit, delete, revert, release, `selectDocumentInListPage`, `doubleClickRowToOpen`; abstract `allColumns()` | Domain subclass passes a `VoucherDomain`. Scroll re-confirmation is `WaitConfig`-driven |
| `VoucherFooterBase` | `waitUntilSaveEnabled`, `clickSave()` -> `DocumentPopup`, `clickClose()` -> `DocumentMessageBox` | Save locator is scoped to the open Add/Edit window; never use an unscoped Save |
| `VoucherDocumentInformationBase` | `fillCommonFields`, `validate*Ui` | Header fields |
| `VoucherSubLedgerInformationBase` | Sub-ledger grid fill | |
| `VoucherListGridHeaderBase`, `VoucherListFooterBase`, `VoucherListGridReader`, `VoucherGridPaginationFinder` | Header filters, paging footer, reading rows, finding a doc across pages | |
| `GridColumnMenu` (static, ~1,000 lines) | Column header menu: sort asc/desc/by priority, reorder, show/hide, filter (contains/exact/text), read column values | Works on `IVoucherListColumn`; flyouts in `columnfilter` (`ChoiceFlyout`, `DateFlyout`, `NumberFlyout`). Proven end-to-end; extend, do not rewrite |

## 2. Facade pages
`GeneralVoucherAdd`, `ApVoucherAdd`, `ArVoucherAdd` compose the components and return `this`. `GeneralVoucherAdd implements CashBankParent, VerifiablePage`. Keep fill logic in components; the facade orchestrates. UI validation entry points: `validateUiContract*`, `uiStage()`.

## 3. Popups
| Class | Purpose |
|---|---|
| `SelectDocumentPopup` | Select documents by number; resets grid scroll; `selectdoc.*` keys in `wait.properties` |
| `DocumentPopup` | Post-save popup; `ButtonText` owns context buttons (Ok Go Ahead, Ignore & Proceed, Proceed Anyway, Stay) |
| `AllocateSitesPopup`, `ReferenceSiteWiseFIFOPopup`, `AdjustmentEntry` | Allocation / adjustment dialogs |
| `PaymentInformationPopup` (abstract) | Template method; subclasses `ApPaymentInformationPopup`, `ArPaymentInformationPopup`, `GvPaymentInformationPopup`, `GvReceiptPaymentInformationPopup`, `ChequeRegisterPaymentInformationPopup`; labels from `PaymentInfoLabel` |
| `pages.Common.DocumentMessageBox` | Yes/No/OK/Proceed/Revert/Delete Anyway message box |
| `PostSaveDialogHandler.forDomain(domain).handle(popup, spec)` | Per-domain post-save dialog flow |
| `com.gsl.popup.PopupHandler` / `PopupMonitor` | Unexpected popup detection |

Parent-aware rule: a popup class locates only inside its own window.

## 4. Menus and navigation components
`TopModuleMenuComponent`, per-module `*HomePage` and side-menu components, `HomePage`, `NavigationUtils`. Menu enums are in `com.gsl.pages.enums.<Module>`.

## 5. Utilities (generic mechanics)
| Utility | Use |
|---|---|
| `SeleniumUtils` | click, sendKeys, getText, getAttribute, elementDisappear, waitForInputReady (all take a log label, `WaitType`) |
| `ActionUtils` | Selenium `Actions` interactions |
| `ExtJsUtils` | radio by label (native click) and passive reads are fine; **legacy / do not use for new code:** `setExtJsComboByLabel`, `setExtJsComboByName`, `setGridCellValue` (they set state through `Ext.ComponentQuery` / store records instead of clicking; use the native combo/grid recipes in [PAGE_COMPONENT_OBJECT_GUIDE](PAGE_COMPONENT_OBJECT_GUIDE.md) 4a) |
| `ExtJsTreeUtils` | tree expand/select |
| `XpathUtils` | `LabelEnum` -> display-field locator |
| `WaitUtils` | explicit waits, mask waits, safe click |
| `JavascriptExecutorUtils` | page/ExtJS readiness, JS click, grid scroll jump (read helpers) |
| `GridCellLocator`, `PageStateDiagnostics`, `ScreenshotUtils` | Cell lookup, state capture, screenshots |

## 5a. Tabbed master windows (sub-ledger masters)
`SubLedgerMasterWindow` (`com.gsl.pages.pagecomponent.Common.subledger`) is a generic window parametrised by `SubLedgerDomain` for Vendor, Customer, Sub Ledger Other/Employee and Channel (facades `VendorAdd`, `CustomerAdd`, ...), composed of `SubLedgerHeaderPanel`, six tab coordinators (`SubLedgerGeneralTab`, `...ProcurementTab`, `...SalesTab`, `...FinanceTab` with `finance/*SubTab`, `...ProductionTab`, `...UdfTab`), `general/*Panel` sections and `SubLedgerFooterBase`. Breakdown into levels, the Vendor screen -> class catalogue, reuse matrix, the per-form tab layout and form-specific field rules, and the proposed generic controls/navigation helpers (tab-by-label, vertical sub-tab, labelled combo/checkbox/spinner/date/memo, `ExtJsGrid`): [PAGE_COMPONENT_OBJECT_GUIDE](PAGE_COMPONENT_OBJECT_GUIDE.md). Missing generic helpers today: tab-by-label, vertical sub-tab, checkbox/spinner/date by label, master site-select popup, grid cell editing.

## 5b. Central field utilities (plan)
Reusable field controls and application-wide fields (Owner Site, Cash/Bank, party picker, document scheme, date, reference, remarks, lookups), their parameters (scope, label source, strategy, enum or string value) and the migration phases away from the duplicated combo/picker code are planned in [CENTRAL_FIELD_UTILITY_PLAN](CENTRAL_FIELD_UTILITY_PLAN.md). Today's reusable core: `SeleniumUtils.fillAndVerifyCommit`, `actAndConfirmStable`, `clickBoundlistOptionAcrossPages`. Add every new control to that plan's catalogue.

## 6. Initialization conventions
- Page objects are created with `new X()` or returned from a navigation/flow call; they read the driver from `DriverManager.getDriver()` at use time (no driver stored in a field across sessions).
- Domain-specific facades set the validation scope (`UiStyleScope.set(VoucherDomain.GV)` in the `GeneralVoucherAdd` constructor).
- A new voucher-like screen: extend the bases; a new simple form: follow `ItemAdd`/`GroupPage` (tab components such as `ItemAddGeneral`).

## Source of Truth
`com.gsl.pages.pagecomponent.Finance.Operations.Common.*`, `com.gsl.pages.Finance.Operations.Common.*`, `com.gsl.pages.Common.DocumentMessageBox`, `com.gsl.popup.*`, `com.gsl.utils.Selenium.*`.

## Status
Partially Verified

## Last Reviewed
2026-11-19

## Known Gaps
- Procurement/Inventory form components (`ItemAdd*`, `GoodsReceiveChallanAdd`, `ScanItemPage`) are not inventoried in detail.
- TODO(verify): exact public method signatures for `ActionUtils`.
