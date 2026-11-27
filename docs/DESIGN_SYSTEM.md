# DESIGN_SYSTEM - the framework's UI-automation design system

The reusable building blocks and the visual/semantic standards the framework enforces: how UI code is structured, how elements are located and named, what the ERP UI is expected to look like (style baseline), and how the framework's own report looks. Entry doc; detail in the linked guides. Related: [ARCHITECTURE.md](ARCHITECTURE.md), [../AGENTS.md](../AGENTS.md).

## 1. Structure standards (page components)
Window -> header + Detail Information (tab container) -> Tab -> Section / vertical Sub-tab / Grid -> Field. One class per level, reuse by parametrising (label enum, layout mode), a per-form layout decides which tabs a form has, form-specific fields are declared with the forms they apply to, every new panel has a production caller. Full guide and the Vendor catalogue: [ui/PAGE_COMPONENT_OBJECT_GUIDE.md](ui/PAGE_COMPONENT_OBJECT_GUIDE.md) (the layout model and generic controls there are **proposed**). Inventory of existing blocks: [ui/UI_COMPONENTS_GUIDE.md](ui/UI_COMPONENTS_GUIDE.md).

## 2. Locator and label rules
- Locators are `private static final By` (or `String.format` templates) in a nested `Loc` class of the owning component, anchored on visible label text with `normalize-space()`, scoped to the owning window/popup; no numeric ExtJS ids, no absolute xpath, no positional `[n]`, no `PageFactory`/`@FindBy` ([ui/LOCATOR_STANDARDS.md](ui/LOCATOR_STANDARDS.md), [ui/LOCATOR_CREATION_GUIDE.md](ui/LOCATOR_CREATION_GUIDE.md)).
- UI text (button, field, menu, column labels, popup titles) lives in Java enums, never in Excel or inline: `CommonButton`, `PaymentInfoLabel`, `VoucherDocumentFormLabel` (`ExtJsUtils.RadioFieldLabel`), `XpathUtils.LabelEnum` + `FormSection`, the `IVoucherListColumn` family, menu enums (`MainMenuType`, `OperationsMenuType`, `SetupMenuType`), `PopupType` ([ui/ENUM_AND_LABEL_STANDARDS.md](ui/ENUM_AND_LABEL_STANDARDS.md)).

### 2b. Central field utilities
Field filling is a design-system layer: generic mechanics (L-A), application-wide fields (L-B: Owner Site, Cash/Bank, party picker, document scheme, date, reference, remarks) and thin domain adapters (L-C), all parametrised by scope, label source, strategy and value (enum constant or string); a new kind of filling is created centrally first. See [ui/CENTRAL_FIELD_UTILITY_PLAN.md](ui/CENTRAL_FIELD_UTILITY_PLAN.md).

### 2a. Fixed dropdown values
Every fixed dropdown list is one enum carrying the exact on-screen label (application order), **the short DB code and the UI default option** (pre-selected; saved when the test changes nothing), and acts as the expected-option contract compared with the live list; master/DB-driven lists are resolved from DB/API instead. Rule, enum shape, drift notification and response workflow: [ui/DROPDOWN_OPTION_CONTRACT_GUIDE.md](ui/DROPDOWN_OPTION_CONTRACT_GUIDE.md).

## 3. Native UI interaction rule (L4 controls are native)
The framework drives the UI like a user. **Allowed JavaScript is passive only:**
| Allowed (observe) | Prohibited (mutate state behind the UI) |
|---|---|
| `JavascriptExecutorUtils.waitForPageLoad()` (`document.readyState`), `waitForExtJS()` (Ext readiness / `Ext.Ajax.isLoading()`, mask state), DOM reads such as the selected radio label | `Ext.ComponentQuery` + `select/setValue/fireEvent`, `Ext.WindowManager.getActive()`, `plugin.startEdit`, `rec.set(...)` / `store.add(...)`, `ExtJsUtils.setExtJsComboByLabel/ByName`, `ExtJsUtils.setGridCellValue`, JS cell/combo openers |
- **Tab movement:** native click on the tab label (`span` with class `x-tab-inner`), wait for the mask to clear, then confirm the tab is active (`x-tab-active`) and a signature field is visible. Never activate a tab through ExtJS.
- **Native combo recipe:** click/focus the input -> clear -> `sendKeys(value)` -> wait for the visible `x-boundlist` -> click the option by `td[@data-qtip='<value>']` (not `normalize-space()='...'`, the highlight span breaks it) -> passive wait -> **verify** the input shows the value; a missing option fails loudly (no ENTER guess, no ExtJS fallback, no silent substitution).
- **Grid cells:** double-click cell -> type into the visible `x-editor` input -> click the matching dropdown row.
- Why: real-user-equivalent actions catch real-user-equivalent bugs (handlers that fire only on a genuine `select`); JS injection produces false passes.
- **Current deviations (proposed migration, not done):** `ExtJsUtils.setExtJsComboByLabel` is called first (native only as fallback) from nine sub-ledger classes and from `APVoucherSubLedgerInformation` / `GeneralVoucherExpenseIncomeDetail`; `SubLedgerFooterBase.clickSave` blurs the active element via JavaScript. See [ui/PAGE_COMPONENT_OBJECT_GUIDE.md](ui/PAGE_COMPONENT_OBJECT_GUIDE.md) and [ui/WAIT_AND_SYNCHRONIZATION.md](ui/WAIT_AND_SYNCHRONIZATION.md).

## 4. UI style baseline (what the ERP UI should look like)
Expected fonts and colours are data, in `env/<env>/data/Finance/UiStyleBaseline.xlsx` (path key `uiStyleBaselinePath` in `exceldata.properties`), read by `UiStyleBaseline` and selected by `UiStyleScope`; the stage and validator are in [ui/UI_VALIDATION_STANDARDS.md](ui/UI_VALIDATION_STANDARDS.md) and [conventions/ui-validation-common-stage.md](conventions/ui-validation-common-stage.md).
- **Sheets:** `Common`, `GV`, `AR`, `AP`, `ReadMe` in the env copies checked. **There is no `SubLedger` sheet**, although `SubLedgerUiSpec`, `SubLedgerUiSpecRegistry` and `VendorUiSpec` exist, so master components resolve to a visible SKIP (`TODO(verify)` per env).
- **Columns:** `Spec, Component, FontSize, FontFamily, FontWeight, Color, BackgroundColor, BorderColor, ElementType, Mandatory, EnabledBeforeFill, EnabledAfterFill, DisplayName, Note`.
- **Resolution per property (first match):** voucher sheet Component row -> voucher sheet Spec row -> Common Component row -> Common Spec row. Blank in a voucher sheet inherits; blank in Common is not checked; `-` is explicitly not checked; no row anywhere = SKIP "no baseline in Excel", never a silent pass. Component names allow `*` wildcards; colours are written `rgb(r, g, b)` (with spaces) or `rgba(0, 0, 0, 0)`.
- **Spec roles** (`FieldStyleSpec`): `FIELD_LABEL, REQUIRED_MARKER, TEXT_INPUT, LOOKUP_INPUT, DATE_INPUT, READONLY_AMOUNT, AMOUNT_VALUE_LABEL, PAIRED_AMOUNT_LABEL, SECTION_HEADER, GRID_HEADER, GRID_CELL_TEXT, GRID_CELL_NUMERIC, STATUS_BADGE, BUTTON, GRID_ROW_BUTTON, FOOTER_LIGHT_BUTTON, POPUP_ADD_BUTTON, DISABLED_STATE`.
- **Observed `Common` values** (from the workbook, read by the exploration pass): font family `Segoe UI, Open Sans`; labels, text/lookup/date inputs, read-only amount, grid header 12px `rgb(51, 51, 51)`; amount value labels 14px; section header 14px `rgb(111, 145, 41)`; required marker 12px `rgb(255, 0, 0)`; grid cells 11px; buttons 11px. Observed live values are the baseline; nothing is invented.
- **Validator:** `UiComponentValidator` checks computed `fontSize, fontFamily, fontWeight, color, backgroundColor, borderColor`, enabled/mandatory state, and records one PASS/FAIL per property; `UiElementType` classifies the control (`TEXT_FIELD, NUMERIC_FIELD, DATE_FIELD, DROPDOWN, SEARCH_FIELD, SEARCH_ICON, TEXT_AREA, CHECKBOX, RADIO, BUTTON, LABEL, DISPLAY_FIELD, FLOATING_GRID, UNKNOWN`). UI validation is always soft (`UiSoftAssertGuardTest`).

## 5. Report visual language (Extent)
Built by `FoldableSectionRenderer` and the reporters; reuse it, do not hand-write HTML.
- **Structure:** a step title is `<name> (<duration>)`; sub-nodes are either nested steps (`StepExecutor.step/stepUnder`) or content nodes (`ExtentLogger.infoHtmlOnChildNode`); every DB level has its own green summary box; Actual Results follows `Test Result` ([execution/LOGGING_AND_REPORTING.md](execution/LOGGING_AND_REPORTING.md)).
- **Section classes:** `.rs-wrap` (wrapper), `.rs-top` (top-level summary), `.rs-ui` background `#EAF2FB` / text `#1F4E79` / border `#B8D4EC`, `.rs-db` `#E6F4F4` / `#2C7A7B` / `#B2D8D8`, `.rs-api` `#F1ECFA` / `#5B3E96` / `#D3C5EC`, `.rs-sub` (collapsible sub-section), `.rs-tbl` (table), `.rs-chev` (chevron).
- **Status badges** (`FoldableSectionRenderer.Status`, `badge(...)`): PASS `#EAF3DE` on `#27500A`; FAIL `#FEE2E2` on `#991B1B`; SKIP `#F1EFE8` on `#5F5E5A`; KNOWN_ISSUE `#FEF3C7` on `#92400E`; pill 11px, `padding:2px 7px`, fully rounded.
- **Row colours** (`ActualResultsLogger.rowHtml`): FAIL row background `#FEF2F2`; KNOWN_ISSUE row `#FFF7ED` with `#E65100` text; PASS transparent. Four-column tables use `WIDTHS_4COL = {18%, 36%, 36%, 10%}`.
- **Green summary box:** `background:#f0fff4; border-left:4px solid #38a169; border-radius:2px; font-family:monospace`, 13px (12px in some level boxes), `&#10003;` / `&#10007;` lines, one top-level `<div>` ([data/DATABASE_GUIDELINES.md](data/DATABASE_GUIDELINES.md) section 8.1).
- **Icons:** inline SVG constants `ICO_MONITOR`, `ICO_DB`, `ICO_API`, `ICO_DOC`, `ICO_FLAG`, `ICO_SUBLEDGER`, `ICO_TABLE`, `ICO_LOOKUP`, `ICO_WARNING` (stroke `currentColor`, so they follow text colour).
- **Side bar:** `src/main/resources/report/sidebar-toggle.{js,css}` (blue header button `#gsl-sidebar-toggle`, hides on test click, state in `localStorage`) and a floating `#rs-tl-btn` injected by the Actual Results script.

Test Data box and node title conventions (sub-boxes per tab/section, Source column, clean values): [TEST_DESCRIPTION_AND_TEST_DATA_BOX_GUIDE](execution/TEST_DESCRIPTION_AND_TEST_DATA_BOX_GUIDE.md).

## 6. Adding a UI or report element
1. Reuse an existing component/enum/renderer first ([ui/UI_COMPONENTS_GUIDE.md](ui/UI_COMPONENTS_GUIDE.md)); parametrise instead of copying.
2. New locator: DOM first, anchored on label text, nested `Loc`, scoped; new label: enum.
3. New interaction: native click/keys only; passive JS for waits.
4. New expected style: add rows to `UiStyleBaseline.xlsx` in every env copy (or accept the visible SKIP).
5. New report section: use `FoldableSectionRenderer` (`sectionOpen/sectionClose/headerLabel`, `Status`, `badge`, `ICO_*`) and the shared row helpers; no ad-hoc colours; escape dynamic strings; a render failure must never fail the test ([ai/ACTUAL_RESULTS_GUIDE.md](ai/ACTUAL_RESULTS_GUIDE.md)).
6. Update this doc and the checklists if a convention changes.

## 7. Known gaps
Native-UI deviations listed in section 3; the missing `SubLedger` baseline sheet; log-category colours in `ExtentLogger` (`LogCategory`, `ReportSeverity`) not documented here; the L4 controls and per-form layout are proposals only.

## Source of Truth
`com.gsl.reports.FoldableSectionRenderer`, `ActualResultsLogger`, `com.gsl.validation.ui.{UiStyleBaseline,UiStyleScope,UiComponentValidator,UiElementType}`, `com.gsl.utils.ui.FieldStyleSpec`, `com.gsl.utils.Selenium.{ExtJsUtils,JavascriptExecutorUtils,XpathUtils}`, `src/main/resources/report/sidebar-toggle.*`, `UiStyleBaseline.xlsx` (env copies), `docs/ui/*`.

## Status
Partially Verified (hex values and class names checked in code; workbook cell values and sheet list come from the exploration pass and were not re-read here).

## Last Reviewed
2026-11-25

## Known Gaps
`TODO(verify)`: workbook contents per environment (the `.xlsx` was not opened here); `FieldStyleSpec` role list and `UiElementType` values quoted from the exploration report; nothing was run.
