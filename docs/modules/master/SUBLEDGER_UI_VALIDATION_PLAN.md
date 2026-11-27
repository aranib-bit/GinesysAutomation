# Sub-Ledger Masters — UI Validation Plan

> **Status update 2026-11-24 (added by the AI-docs pass; original text below left intact):** `SubLedgerUiSpec` (an interface), `SubLedgerUiSpecRegistry`, `SubLedgerUiValidationStage` and `SubLedgerMasterWindow.uiStage()` now exist on disk (not run live); `UiStyleScope.set(SubLedgerDomain)` selects the `SubLedger` sheet. Whether baseline rows exist in every env `UiStyleBaseline.xlsx` is `TODO(verify)`. Sections below describing these as *Planned* are the original design.

> **Decision 2026-11-26 (added by the AI-docs pass; answers the open question on the `Options` source):** expected option lists for **fixed** dropdowns are **enum constants** (one enum per list, exact labels, application order), declared as the field's contract in the spec and compared with the live list (`NEW_IN_APP` / `MISSING_IN_APP`); the workbook `Options` column is only an observed-value lock-in, and master/DB-driven lists are not option contracts. See [DROPDOWN_OPTION_CONTRACT_GUIDE](../../ui/DROPDOWN_OPTION_CONTRACT_GUIDE.md).

UI validation for the five tabbed master add/edit windows: **Vendor, Customer, Sub Ledger - Other, Sub Ledger - Employee, Channel** (all `finsl`). It extends the common UI validation stage that already protects the GV/AP/AR voucher forms, and slots into the sub-ledger flow described in [SUBLEDGER_REVIEW_AND_REVISED_PLAN.md](SUBLEDGER_REVIEW_AND_REVISED_PLAN.md) (Section 4.5, step `UI Validation`) and [SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md](SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md).

Status: **plan only; no UI-validation code exists for master forms yet.** Anything about master-form locators, labels or DOM is `TODO(verify)` until observed live — per the project rule, observed live values become the baseline; nothing is invented.

Related standards: [docs/ui/UI_VALIDATION_STANDARDS.md](../../ui/UI_VALIDATION_STANDARDS.md), [docs/conventions/ui-validation-common-stage.md](../../conventions/ui-validation-common-stage.md).

---

## 1. Current state

| Area | State |
|---|---|
| Voucher stage | `validation/ui/voucher/VoucherUiValidationStage` + `VoucherUiSpec` (AP, AR; GV still on its own recorder). AR/AP last live run passed. |
| Master forms | **No UI-validation hook** in `SubLedgerMasterWindow`, `Common/subledger/*`, `flow/master/*` or `CreateVendor`. |
| Generic building blocks (reusable as is) | `UiComponentValidator` (`validateFieldBaselined`, `validateFieldBeforeAfterBaselined`, `validateButton`, `validateButtonIfPresent`, `validateAbsentByDesign`, `validateSectionHeader`, `validateRequiredMarker`), `UiValidationReporter`, `UiFailureCollector`, `UiValidationFailure`, `UiStyleBaseline`, `UiKnownIssues`, `FieldStateProbe`, `UiElementType`, `FieldStyleSpec`. |
| Voucher-specific (not reusable) | `VoucherUiSpec` (Document Information panel, grid columns, footer, popups), `VoucherGridChrome`, `PopupUi`/`PaymentPopupUi`, `VoucherFillUiRecorder`, `UiStyleScope` (holds only a `VoucherDomain`). |
| Switches | `validation.ui.enabled` (run or not) and `report.validation.ui.enabled` (full tree vs failures only), resolved by `ValidationSwitches`. No new switch needed. Forced off for `-Dfw.feature=AUDIT`. |
| Baseline workbook | `Finance/UiStyleBaseline.xlsx` per env (`uiStyleBaselinePath`): sheets `Common`, `GV`, `AR`, `AP`, `ReadMe`; 14 columns (`Spec, Component, FontSize, FontFamily, FontWeight, Color, BackgroundColor, BorderColor, ElementType, Mandatory, EnabledBeforeFill, EnabledAfterFill, DisplayName, Note`). The 10 env copies exist in **two md5 variants** (4 + 7 identical), so they are not in sync. |
| Failure semantics | `PASS`, `FAIL`, `SKIP`, `KNOWN_ISSUE`. Missing baseline = visible SKIP showing the observed value. UI results are always soft and surface only at `finalizeAsserts`. |

---

## 2. What differs between master forms and vouchers

| Need | Master form | Existing support | Gap |
|---|---|---|---|
| Window title | `Add Vendor`, `Add Customer`, `Add Sub Ledger - Other`, `Add Sub Ledger - Employee`, `Add: Channel` (`SubLedgerDomain.getAddFormHeader/EditFormHeader`; strings `TODO(verify)` in UI) | `SubLedgerMasterWindow.verifyOnThisPage` matches loosely (`equalsIgnoreCase` or `contains`) | Strict window-title check with PASS/FAIL/SKIP |
| Tabs | General, Procurement, Sales, Finance, Production, UDF (per domain, below); Finance and General have sub-tabs | `VendorTab` enum, private `Loc.TAB_*` locators, `switchToTab()` | No tab presence / visible / enabled check; nothing reads ExtJS `x-tab-disabled` |
| Header fields | ID, Name, Alias | `SubLedgerHeaderPanel`, `VendorFieldLabel` (Vendor-only label strings) | Component key per field; labels are inline `contains()` matches |
| Mandatory marker | Asterisk next to label | `validateRequiredMarker` | Master DOM marker unknown (`TODO(verify)`); voucher marker locator is itself flagged unverified |
| Enabled state | Per domain (e.g. Channel's Procurement tab disabled) | `FieldStateProbe`; baseline `EnabledBeforeFill`/`EnabledAfterFill` | Baseline has no sub-ledger sheet or domain key |
| Conditional fields | TDS Applicable → TDS Source; Is Marketplace → Marketplace Channel Code; GST Category → GSTIN; Shipping same as Billing | Locators exist (`IS_MARKETPLACE_*`, `MARKETPLACE_CHANNEL_INPUT`, `PAN_INPUT`, `GSTIN_INPUT`, `TDS_SOURCE_INPUT`) | No condition → visibility rules; `validateFieldBeforeAfterBaselined` can express before/after |
| Combo option sets | Class Name, Company Type, Industry Type, GST Category, Tax Region, … | `PickerUi` is voucher-picker only | No option-set check, no `Options` baseline column |
| Radio groups | Is Marketplace, Recalculate Tax, Auto GST doc, PAN Available, TDS Applicable (Yes/No) | None | No radio `UiElementType` |
| Footer | Save, Close | `SubLedgerFooterBase` locators | No enabled/style check (`validateButton` is reusable) |
| Placeholder / tooltip / tab order | Not checked anywhere | None | New checks |

---

## 3. Per-domain scope

Tab presence comes from the cross-entity matrix in the architecture doc (Section 1.1); the expected enabled/visible state of each tab lives in the **baseline workbook**, not in code.

| Domain | `clstype` source | Window title (add) | ID / Name labels | Tabs | Domain-specific UI checks |
|---|---|---|---|---|---|
| Vendor | class `S` | `Add Vendor` | `Vendor ID` / `Name` | General, Procurement, Sales, Finance, Production, UDF | All six tabs; Procurement six panels (Doc, Item, Price, Order, Payment, Logistics); Finance sub-tabs Statutory / Ledgers / General Ledger / TDS; TDS Applicable → TDS Source |
| Customer | class `C` | `Add Customer` | `Customer ID` / `Name` | General, Procurement, Sales, Finance, UDF | Flat (inline fieldset) billing/shipping rendering; Sales credit settings; no Production tab |
| Sub Ledger - Other | class `O` | `Add Sub Ledger - Other` | `Sub Ledger ID` / `Name` | General, Finance, UDF | Cheque label, PAN and GST fields in the Class panel; vertical billing sub-tabs |
| Sub Ledger - Employee | class `E` | `Add Sub Ledger - Employee` | `Employee ID` / `Name` | General, Finance, UDF | Same shape as Other |
| Channel | class `H` | `Add: Channel` | `Channel ID` / `Channel Name` | General, Procurement (**disabled**), Finance, UDF | Marketplace panel (Is Marketplace, Recalculate Tax, auto GST doc number, Marketplace Channel Code); disabled Procurement tab asserted from workbook, not skipped |

`clstype` is a column of `admcls` (not `finsl`), verified on clone-staging 2026-11-20. Window-title and label strings above come from the architecture doc and `SubLedgerDomain`; they are `TODO(verify)` against the live UI.

---

## 4. Design

Mirror the voucher stage; share the plumbing, do not duplicate the stage's logic.

### 4.1 `UiStyleScope` generalisation
`UiStyleScope` (`validation/ui/UiStyleScope.java`) currently holds a `VoucherDomain`.
- Change it to hold a sheet-name string. Keep `set(VoucherDomain)` as a delegate so GV/AR/AP behave identically.
- Add `set(SubLedgerDomain)` → sheet `SubLedger`, plus a `domainKey` thread-local (`VENDOR`, `CUSTOMER`, `SUBLEDGER_OTHER`, `SUBLEDGER_EMPLOYEE`, `CHANNEL`).
- `UiStyleBaseline` lookup order for masters: `SubLedger` row `<DOMAIN>.<COMPONENT>` → `SubLedger` row `<COMPONENT>` → `Common` row. Reuse the existing wildcard matcher (longest literal wins).
- Set the scope in `SubLedgerMasterWindow`'s constructor (as `ApVoucherAdd` does); `TestListener` already clears it per test.
- `UiStyleBaseline.describe()` should print "Common + SubLedger".

### 4.2 `SubLedgerUiSpec` (data only, one per domain)
Package `validation/ui/master/`. Mirrors `VoucherUiSpec`:
- `domain()`; `windowTitle(isEdit)` from `SubLedgerDomain`.
- `tabs()` → `TabSpec {key, label, locator, subTabs}`. Visible/enabled **expectations are not in the spec**; they come from the workbook.
- `fields(tab)` → `FieldSpec {component key, label text, label locator, marker locator, input locator, FieldStyleSpec, element type}`.
- `conditions()` → `{trigger, fields that appear/enable}` (TDS, Marketplace, GST, Shipping=Billing).
- `footerButtons()` → Save, Close.
Seed from `VendorTab`, `VendorFieldLabel` and the `Loc` constants in `SubLedgerClassPanel`, `SubLedgerHeaderPanel` and the finance sub-tabs; move inline XPaths into the spec so each locator is declared once.

### 4.3 `SubLedgerUiValidationStage`
Beside the spec; same shape as the voucher stage API:

```
SubLedgerUiValidationStage.forSpec(spec)
  .blankForm(level, isEdit)    // window title, header fields, every tab (read-only visit), footer
  .tabFill(tab, Runnable, level) // before/after snapshot around that tab's real fill
  .afterFill(level)            // filled-form checks
  .holdForFill() / .finishDeferred()
```

- No-op when `ValidationSwitches.run(Area.UI)` is false (same pattern as the voucher stage).
- Conditional fields are observed **inside the real fill** (listener pattern like `VoucherFillUiRecorder`), never by extra clicks. Tab switching is read-only navigation and is allowed; the stage must not toggle radios or checkboxes.
- `SubLedgerMasterWindow.uiStage()` builds the stage lazily so the blank-form snapshots survive to the after-fill call (as `ApVoucherAdd.uiStage()` does).

### 4.4 Report node tree
Rendered under the `UI Validation` step by `UiValidationReporter.renderStepTree`:

```
UI Validation
├─ UI Validation Summary        (counts + baseline describe line)
├─ Known Issues                 (only if any)
└─ UI Full Validation Details
   ├─ Window                    (title)
   ├─ Header Information        (ID, Name, Alias)
   ├─ General                   → General Information / Class / Billing Details / Shipping Details
   ├─ Procurement               → Document / Item / Price / Order / Payment / Logistics   (domain-conditional)
   ├─ Sales                     → Document / Agent / Credit / Logistics                   (domain-conditional)
   ├─ Finance                   → Statutory / Ledgers / General Ledger / TDS
   ├─ Production, UDF           (Vendor: Production; all: UDF)
   └─ Page Footer               (Save, Close)
```

Add these titles to `UiValidationReporter.nodeRank` so the order is stable. Tabs a domain does not have are not rendered (not a skip).

### 4.5 Baseline workbook: new `SubLedger` sheet
In `Finance/UiStyleBaseline.xlsx` (the path key `uiStyleBaselinePath` is Finance-specific; adding a sheet is the least invasive option; a separate master workbook would need a new `ExcelDataConfig` key).
- Same 14 columns. Register new behaviour columns in `UiStyleBaseline.ATTRIBUTE_HEADERS`: `Visible` (Yes/No), `Options` (`|`-separated or `-`), `Placeholder`, `Tooltip`, `TabOrder`.
- Components `<DOMAIN>.<COMPONENT>` with wildcards, e.g. `WINDOW_TITLE`, `HEADER_ID`, `HEADER_NAME`, `TAB_PROCUREMENT`, `CHANNEL.TAB_PROCUREMENT` (`EnabledBeforeFill=DISABLED`), `GENERAL_CLASS_NAME`, `GENERAL_IS_MARKETPLACE`, `FINANCE_TDS_APPLICABLE`, `FINANCE_TDS_SOURCE`, `FOOTER_SAVE`, `FOOTER_CLOSE`.
- Add master `FieldStyleSpec` roles (e.g. `TAB_HEADER`) with `Spec` rows in `Common`. A role without a row is a SKIP.
- **Values are observed, not invented.** Populate through a one-off POI scratch tool reading live values; until then every check is a visible SKIP that shows the observed value.
- **Sync first:** the 10 existing env copies come in two md5 variants. Identify the differences and reconcile before adding the sheet to every `env/*` copy.

### 4.6 New checks to add to `UiComponentValidator`
None of these exist today: tab presence / visible / enabled (`x-tab-disabled`, `aria-disabled`), combo option set, placeholder, tooltip, tab order, radio `UiElementType`, strict window title. Each goes inside the existing `guarded()` wrapper so a wrong master locator gives one "element presence" FAIL, not an aborted run.

### 4.7 Flow wiring
In `SubLedgerPredicateFactory.positiveCreateBehavior` and `CreateVendor` (the other four tests follow the same shape):

| Position | Step | Notes |
|---|---|---|
| After `Open Add Form` and `verifyOnThisPage` | `Capture blank-form UI state` | `uiStage().blankForm(CONTRACT, false).holdForFill()` |
| Around each tab fill (`fillGeneralTab`, procurement block, `fillFinanceTab`) | per-tab before/after capture | `Runnable` pattern like the voucher `headerFill`; checks are not placed inside the fill methods |
| After the last fill, before `Click Save` | `UI Validation` (soft, `Kind.UI`) | `uiStage().afterFill(CONTRACT).finishDeferred()` |
| `Finalize save assertions` | unchanged | `finalizeAsserts` already flushes held UI results and includes `UiFailureCollector.pending()` in the `CombinedValidationError` |

`negativeFormValidationBehavior` runs `blankForm` only (no filled-form checks).

### 4.8 Failure, SKIP and known-issue semantics
- Statuses unchanged. Missing baseline = SKIP with the observed value; domain-absent field = "SKIP not present by design" via `validateAbsentByDesign`.
- A disabled-by-design tab (Channel Procurement) is **asserted** from the `Visible` / `EnabledBeforeFill` cells, not skipped.
- `UiKnownIssues` only for a confirmed defect awaiting a fix (matched on component, property, exact actual value). Style drift is fixed in the workbook.
- UI results are always soft; `UiSoftAssertGuardTest` must cover the new stage class.

### 4.9 Configuration
No new switch. `validation.ui.enabled` and `report.validation.ui.enabled` already apply through `ValidationSwitches`. Optional later: `validation.ui.master.tabs` (visit every tab) if tab-switch cost matters; it would go in `FrameworkConfig`, never hard-coded.

---

## 5. Unit tests (run with `-Denv=clone-staging`)

Under `src/test/java/com/tests/Validation/`:
- `SubLedgerUiSpecTest` — unique component keys per domain; Channel Procurement resolves to disabled; tab set per domain matches Section 3.
- Baseline tests — `SubLedger` sheet resolves `<DOMAIN>.<COMPONENT>` before the plain component and before `Common`; each new column parses; an unknown value raises `IllegalArgumentException` naming the component.
- `UiStyleScope` — `VoucherDomain` still gives `GV`/`AR`/`AP`; `SubLedgerDomain` gives `SubLedger`; `clear()` resets both.
- Stage tests with fake locators — node order, SKIP when not baselined, hold-then-render merge into one tree, nothing runs when `run=false`.
- Extend `UiSoftAssertGuardTest` so the new stage class is covered.

---

## 6. Phasing

1. `UiStyleScope` generalisation + baseline lookup order + tests (no behaviour change for GV/AR/AP; existing `UiValidationStandardsTest` must stay green).
2. `SubLedgerUiSpec` + `SubLedgerUiValidationStage` for **Vendor** (blank form, tabs, header, footer); wire into `CreateVendor`; first live run on clone-staging produces mostly SKIP rows (expected).
3. Capture observed values into the `SubLedger` sheet (POI scratch tool), sync all env copies.
4. Add per-tab before/after and conditional-field checks.
5. Specs for Sub Ledger Other and Employee (smallest tab set), then Customer, then Channel (disabled Procurement tab).

## 7. Verification

- `.\mvnw.cmd test-compile`, then the UI validation unit tests with `-Denv=clone-staging`.
- Confirm AR/AP/GV UI validation results are unchanged after the `UiStyleScope`/baseline change (same sheets, same counts).
- Live: re-run only the new Vendor scenarios; check the `UI Validation` node order against Section 4.4 and that every SKIP shows an observed value.
- Doc audit with the `doc-auditor` agent.

## 8. Risks

- Master locators are unverified and use loose `contains()` matching; expect SKIP / "element not found" rows on the first live run.
- The shared `UiStyleBaseline` change must keep GV/AR/AP identical.
- The two baseline workbook variants must be reconciled before a new sheet is added to all envs.
- Label and window-title strings in Section 3 come from docs and an enum, not the live UI.

## Source of Truth
`src/main/java/com/gsl/validation/ui/` (`UiComponentValidator`, `UiValidationReporter`, `UiStyleBaseline`, `UiStyleScope`, `voucher/VoucherUiValidationStage`, `voucher/VoucherUiSpec`); `src/main/java/com/gsl/enums/SubLedgerDomain.java`; `src/main/java/com/gsl/pages/pagecomponent/Common/subledger/`; `src/main/java/com/gsl/flow/master/SubLedgerSaveFlowSteps.java`; `src/test/resources/env/*/data/Finance/UiStyleBaseline.xlsx`.

## Status
Plan only. Voucher UI validation facts verified by reading source on 2026-11-20. Master-form DOM, labels and window titles are `TODO(verify)`.

## Last Reviewed
2026-11-20

## Known Gaps
- No master-form UI validation code exists.
- Master locators, mandatory marker DOM, tab disabled class and window titles unverified against the live UI.
- Baseline workbook env copies are not in sync (two md5 variants).
- Combo option sources (workbook vs DB) not decided.
