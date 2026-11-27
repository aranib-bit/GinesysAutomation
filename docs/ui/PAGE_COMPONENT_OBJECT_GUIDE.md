# Page component object guide: tabbed forms (worked example: Add Vendor)

How to break a tabbed ERP form into page-component classes so that sections and tabs are reused across similar forms, a tab can exist in one form and not another, and a field can belong to one form only. Worked example: the **Add Vendor** window and its siblings (Customer, Sub Ledger Other, Sub Ledger Employee, Channel).

Read with: [LOCATOR_CREATION_GUIDE](LOCATOR_CREATION_GUIDE.md), [ENUM_AND_LABEL_STANDARDS](ENUM_AND_LABEL_STANDARDS.md), [UI_COMPONENTS_GUIDE](UI_COMPONENTS_GUIDE.md), [NEW_TEST_FROM_SCRATCH_GUIDE](../ai/NEW_TEST_FROM_SCRATCH_GUIDE.md) Step 4, [utility-layering](../conventions/utility-layering.md), [test-quality-guardrails](../conventions/test-quality-guardrails.md).

> **Legend.** Items marked **(proposed)** do **not** exist in the repo yet; everything else was read from the code on 2026-11-25. Do not cite a proposed class as existing.

## 1. The hierarchy (what you see on screen = what you code)
```
WINDOW   "Add Vendor" / "Add Customer" ...                  SubLedgerMasterWindow(domain)   [exists, generic]
│                                                           thin facade per master: VendorAdd, CustomerAdd ...
├── L1  VENDOR INFORMATION   (always present)               SubLedgerHeaderPanel            [exists]
│        ID* · Name* · Alias     (labels from SubLedgerDomain)
├── L1  DETAIL INFORMATION   (the tab container)            DetailInformation               (proposed)
│   ├── L2  TAB General
│   │     ├── L3 SECTION Information
│   │     ├── L3 SECTION General
│   │     └── L3 SECTION Billing Details  (+ Shipping Details, vertical sub-tab)
│   ├── L2  TAB Procurement        ├── L3 SECTIONS Item / Price / Order / Payment / Document Settings / Incoming Logistics
│   ├── L2  TAB Sales              ├── L3 SECTIONS Document Settings / Agent Details / Credit Settings / Credit Verification / Outgoing Logistics
│   ├── L2  TAB Finance            ← has its own vertical sub-tab strip
│   │     ├── L3 SUB-TAB Statutory       → SECTIONS Registration Numbers · Bank Details
│   │     ├── L3 SUB-TAB Ledgers         → SECTION  Purchase Ledgers
│   │     ├── L3 SUB-TAB General Ledger  → GRIDS Allow-to-Transact Ledgers · Applicable Sites
│   │     └── L3 SUB-TAB TDS             → TDS Applicable + Source · GRIDS TDS Information · Exception Details
│   ├── L2  TAB Production         → SECTION Manufacturing Settings
│   └── L2  TAB User Defined Fields→ SECTION E / PRE / T / M fields
├── FOOTER  Save · Close                                    SubLedgerFooterBase             [exists]
└── L4  FIELDS / CONTROLS (the leaves, reused everywhere)   Labeled* widgets                (proposed)
```

| Level | Is | Owns | Must not |
|---|---|---|---|
| WINDOW facade | the modal; one per master | choosing which tabs exist (from the layout), header, footer, `VerifiablePage` check | contain field locators or fill logic |
| L1 Vendor Information / Detail Information | header block; tab container | header fields; the tab strip and which tab is open | touch the DOM of a section |
| L2 Tab | one tab | selecting itself; which sections/sub-tabs it contains | fill fields directly (delegates to sections) |
| L3 Section / Sub-tab / Grid | one fieldset, vertical sub-tab or grid | its `Loc` class, its label enum, its `set/get` methods | know another section or a concrete master/DTO |
| L4 Field/control | one labelled control | typing, selecting, checking, reading, enabled/read-only state | know the form it sits on |

Rule: **a parent only chooses and orders its children; only a section/grid class touches the DOM, and only through the L4 controls.**

## 2. Current state in the repo (read 2026-11-25)
| Piece | Class (package `com.gsl.pages.pagecomponent.Common.subledger` unless noted) | Status |
|---|---|---|
| Window facade | `SubLedgerMasterWindow` (abstract, `implements VerifiablePage`, ctor `(SubLedgerDomain)` calls `UiStyleScope.set(domain)`, lazy `uiStage()`) | exists, generic |
| Domain facades | `VendorAdd`/`VendorListPage` (`com.gsl.pages.Procurement.Setup`), `CustomerAdd`/`CustomerListPage` and `ChannelAdd`/`ChannelListPage` (`com.gsl.pages.SalesDistribution.Setup`), `SubLedgerOtherAdd`/`SubLedgerEmployeeAdd` + list pages (`com.gsl.pages.Finance.Setup`) | exist, thin (`super(SubLedgerDomain.X)`) |
| List page | `SubLedgerListPageBase<TAdd, TSelf>` | exists |
| Header / footer | `SubLedgerHeaderPanel`, `SubLedgerFooterBase` | exist |
| Domain enum | `com.gsl.enums.SubLedgerDomain` (`VENDOR`, `SUB_LEDGER_OTHER`, `SUB_LEDGER_EMPLOYEE`, `CUSTOMER`, `CHANNEL`; carries display name, `clsType`, module/menu, window headers, ID/name labels) | exists; **no tab/section/field capabilities** |
| General tab | `SubLedgerGeneralTab` + `general/SubLedgerGeneralInformationPanel`, `general/SubLedgerClassPanel` (mixed bag of fields from several masters), `general/SubLedgerBillingDetailsPanel`, `general/SubLedgerShippingDetailsPanel` | exist |
| Finance tab | `SubLedgerFinanceTab` + `finance/SubLedgerFinanceStatutorySubTab`, `...LedgersSubTab`, `...GeneralLedgerSubTab`, `...TdsSubTab` | exist; grids only click Add Row / Select Site |
| Procurement, Sales | `SubLedgerProcurementTab` (4 combos), `SubLedgerSalesTab` (3 combos) | exist, **flat** |
| Production, UDF | `SubLedgerProductionTab`, `SubLedgerUdfTab` | exist, only click the tab |
| Tab enum / label enums | `VendorTab`, `VendorFieldLabel`, `VendorProcurement*Panel` | **do not exist** (older plan docs list them; removed as dead code, VR-10) |

A stale duplicate stub `pagecomponent/Procurement/Setup/VendorListPage.java` still exists next to the real `pages/Procurement/Setup/VendorListPage` (see [naming-conventions](../conventions/naming-conventions.md)); delete it, do not extend it.

Known weaknesses to design away: all six tabs are built for every master (no gating); tab switching is copy-pasted in six `switchToTab()` methods and reading `page.financeTab()` clicks as a side effect; `setCombo` is declared in 7 classes (Procurement/Sales tabs, Ledgers/Statutory/TDS sub-tabs, Class and General Information panels) and `setInput` in 5; unscoped Yes/No radio xpaths (`PAN_YES_RADIO` in both `SubLedgerFinanceStatutorySubTab` and `SubLedgerClassPanel`, scoped to the window only) and positional `input[1]` fallbacks; `SubLedgerDomainFiller.forDomain` is an `if (VENDOR)` that imports a Vendor DTO; only `VENDOR` has a `SubLedgerUiSpec` registered.

## 3. Add Vendor: screenshot -> class catalogue
Reuse column: **All** = all five masters, **V** = Vendor only until another master's screens are checked (`TODO(verify)` for the other four: only Vendor screenshots were reviewed).

| Tab / sub-tab | Section / grid (fields seen on the screens) | Class | Reuse |
|---|---|---|---|
| header | Vendor ID*, Name*, Alias | `SubLedgerHeaderPanel` | All |
| General | **Information**: Company Type, Industry Type, Product Type, Brand Name, Director/Owner Name | `SubLedgerGeneralInformationPanel` | All |
| General | **General**: Class Name*, Class Type (read-only), AR Ledger*, Transporter Name, Remarks | `ClassificationPanel` (exists, `Common/subledger/general`; common fields) + per-master extras (`SubLedgerClassPanel` holds the mixed set today) | common All; extras per master |
| General > Billing Details | Contact Person Name*/Mobile*, Address, City, Std Code, District, State, Pin, Country, Phone Office 1-3, Fax, Residence, Email, Alt email, Website | `SubLedgerBillingDetailsPanel` | All (layout vertical vs inline, see 5.1) |
| General > Shipping Details | same-as-billing, contact, address, city, pin | `SubLedgerShippingDetailsPanel` | masters that have it |
| Procurement | **Item Settings** (RSP/WSP markup %, round-off mode, multiples), **Price Settings** (populate basic price, apply %, markdown on, round off), **Order Settings** (PO booking currency, deliver within days, buffer days, PO limit), **Payment Settings** (allow cash discount), **Document Settings** (Tax Region, Trade Group, Purchase Term, Purchase Form, Due Date Basis, Allow Consignment Purchase), **Incoming Logistics** (Logistics, Gate Entry applicable) | `ItemSettingsPanel`, `PriceSettingsPanel`, `OrderSettingsPanel`, `IncomingLogisticsPanel` (`Common/subledger/procurement`), `DocumentSettingsPanel` (`Common/subledger/common`) all exist; `PaymentSettingsPanel` not found on disk (`TODO(verify)` name or missing) | V (Customer/Channel: verify) |
| Sales | **Document Settings** (Trade Group, Sales Term, Sales Form, Price List Name; disabled on Vendor), **Agent Details** (Agent, Commission %), **Credit Settings** (Credit Rating, Invoice due days, Interest %), **Credit Verification** (rule violation depends on, credit limit, tolerance, overdue days/amount), **Outgoing Logistics** | `DocumentSettingsPanel` (**same class as Procurement**, other label enum), `AgentDetailsPanel`, `CreditSettingsPanel`, `CreditVerificationPanel`, `LogisticsPanel` (**same class**, Outgoing) (proposed) | Customer shares credit panels (verify) |
| Finance > Statutory | **Registration Numbers** (PAN Available radio, PAN*, CIN, GST Category*, GSTIN, GST State, Taxpayer type, GSTIN status, Verified On, Transporter ID, VAT/CST/Excise/Service Tax with Dated, Service Tax Category, SSI, Micro & Small), **Bank Details** (Bank, Account, MICR, IFSC, RTGS, Cheque Label) | `SubLedgerFinanceStatutorySubTab` -> `RegistrationNumbersPanel` + `BankDetailsPanel` (exist, `Common/subledger/finance`) | All |
| Finance > Ledgers | Purchase Ledger, Purchase Return Ledger | `SubLedgerFinanceLedgersSubTab` | V |
| Finance > General Ledger | grids "Allow to Transact with these Ledgers" and "Applicable Sites" (Add Row, Select Site, search, clear filter) | `SubLedgerFinanceGeneralLedgerSubTab` + `TransactLedgersGridUtil` (exists; see 4b) | All |
| Finance > TDS | TDS Applicable, Specify TDS Source, grid TDS Information (OU, TDS Name, Section), grid Exception Details (Date From/To, Certificate No, Max Limit, TDS Rate) | `SubLedgerFinanceTdsSubTab` + `TdsGridUtil` (exists; see 4b) | All |
| Production | Manufacturing Settings (allow stock point selection, max overdue days spinner, overdue action combo) | `ManufacturingSettingsPanel` (proposed) | V |
| User Defined Fields | E1-E10 combos, PRE1-PRE10 combos, T1-T10 text, M1-M2 memo | `UdfFieldsPanel` (proposed, range/enum driven) | All |
| footer | Save, Close | `SubLedgerFooterBase` | All |

Reuse across tabs: the Procurement and Sales **Document Settings** are one class (a combo/checkbox list driven by a label enum), and Incoming/Outgoing **Logistics** are one class (enum of checkbox labels); do not write four classes.

## 4. L4 controls (proposed, generic)
The detailed layering (L-A mechanics, L-B application-wide fields such as Owner Site / Cash-Bank / party picker, L-C domain adapters), the parameterised API (enum values passed in, labels from the caller), the migration phases and the rule "a new kind of filling is created centrally first" are in [CENTRAL_FIELD_UTILITY_PLAN](CENTRAL_FIELD_UTILITY_PLAN.md); the controls below are that plan's L-A layer.
**Introduce a control together with its first caller** (guardrail G14: no class without a production caller in the same change; do not build the whole control set up front). Create once, reuse in every section (package per [utility-layering](../conventions/utility-layering.md): generic mechanics in `com.gsl.utils.Selenium` or `pages/pagecomponent/Common/controls`, accept only a container scope + a label enum, never a domain type):
`LabeledTextField`, `LabeledMemo`, `LabeledCombo`, `LabeledCheckbox`, `LabeledSpinner`, `LabeledRadioGroup`, `LabeledDateField`, `ExtJsGrid` (`addRow`, `editCell`, `search`, `selectSite`, `rowCount`). They replace the per-class `setCombo`/`setInput` copies and put the typing sequence, mask waits and logging in one place. Existing building blocks to wrap, not rewrite: `ExtJsUtils.setExtJsRadio/YesNo`, `SeleniumUtils.click/sendKeys/isElementPresent`, `WaitUtils`, `GridCellLocator`. Missing today (no generic helper): tab-by-label, vertical sub-tab, checkbox-by-label, spinner-by-label, date picker, master site-select popup, grid cell editing. `LabeledCombo` for a fixed list takes the list's **contract enum** (options typed by enum, optional contract check against the live list: [DROPDOWN_OPTION_CONTRACT_GUIDE](DROPDOWN_OPTION_CONTRACT_GUIDE.md)); a master-driven combo takes a string resolved from DB/API. The Vendor Procurement screens (Item/Price/Order/Payment Settings, e.g. Markdown on Item) need such enums before their panels are written.
**All L4 controls are native-only** (section 4a): never `ExtJsUtils.setExtJsComboByLabel/ByName` or `setGridCellValue` (they inject through `Ext.ComponentQuery`/store records).
L1 navigation helpers (proposed): `ExtJsTabs.select(scope, label)` and a vertical sub-tab equivalent, replacing the six copy-pasted `switchToTab()`; make opening a tab an **explicit** call (`detail.open(SubLedgerTab.FINANCE)`) instead of a click hidden in an accessor.

## 4a. Native UI interaction rule (mandatory; no ExtJS calls to drive the UI)
**Rule:** every interaction is what a user does: Selenium click / double-click / `sendKeys` / TAB on DOM xpaths (`SeleniumUtils`, `ActionUtils`, `WaitUtils`). JavaScript is allowed only to **observe** (passive waits and reads). Driving state through ExtJS internals hides real UI bugs, because handlers that fire only on a genuine `select`/`change` are bypassed, and the test can pass while the screen is broken.

| Allowed (passive: observe, never mutate) | Prohibited (drives or changes UI state) |
|---|---|
| `JavascriptExecutorUtils.waitForExtJS()` / `waitForPageLoad()` (readiness, `Ext.Ajax.isLoading`, mask state), `WaitUtils` mask/overlay waits | `Ext.ComponentQuery.query(...)` + `select` / `setValue` / `fireEvent` / `collapse` (`ExtJsUtils.setExtJsComboByLabel`, `setExtJsComboByName`) |
| DOM reads through the driver: selected radio, input value, tab `x-tab-active`, `.x-form-invalid-field`, computed style | `Ext.WindowManager.getActive()` to locate dialogs; `plugin.startEdit(...)`; `rec.set(...)` / `store.add({})` / `ExtJsUtils.setGridCellValue` to inject data behind the grid |
| `ExtJsUtils.queryInvalidFields()` as a **diagnostic read** only (it reads `isValid()` through `Ext.ComponentQuery`; prefer the DOM class `x-form-invalid-field`, `TODO(verify)`) | Activating a tab, combo or checkbox by script instead of clicking it; `document.activeElement.blur()` style DOM pokes (use a native TAB or click-away) |

**Tab movement (standard).** Native click on the tab label inside the window container (`//span[normalize-space()='<Tab>' and contains(@class,'x-tab-inner')]`, see `SubLedgerGeneralTab.switchToTab()`), then wait with the passive waits above, then **assert the tab really became active** (`x-tab-active` on that tab and one signature field of the tab visible). A failed switch fails the step; it is never retried by script. The `waitForExtJS()` that follows every tab click in the sub-ledger classes is a passive wait and is fine; what must not appear is any call that activates the tab or sets a field through Ext. Vertical sub-tabs use the same native click + active-state assertion.

**Combo / dropdown (standard native recipe).** Click or focus the combo input -> clear -> `sendKeys(value)` -> wait for the visible `x-boundlist` -> click the option by `td[@data-qtip='<value>']` (not `normalize-space()='...'`: the highlight span breaks it) -> passive wait -> **read the input back and assert it shows the chosen value** (`SeleniumUtils.fillAndVerifyCommit` is the existing "type -> TAB -> read-back" helper; `SeleniumUtils.clickBoundlistOptionAcrossPages` handles paged boundlists; both are used by `VoucherDocumentInformationBase` for Cash/Bank, GL and Sub-Ledger). If the option is not in the list, fail with a message naming the label and value: no ENTER/TAB guess, no Ext fallback, no silent default.

**Other controls.** Checkbox: click the label/box and read the checked state back. Radio/Yes-No: native click (`ExtJsUtils.setExtJsRadio` already clicks natively; reading the selected radio is a passive DOM read). Spinner: focus, select all, type, TAB. Date field: type in the field (or open the picker and click the day), TAB, read back. Grid cell: double-click the cell -> type into the visible `x-editor` input -> click the matching boundlist row or TAB -> read back (see memory-backed canonical example `setDeductTdsNative`); never `setGridCellValue`.

**Where the sub-ledger layer breaks the rule today (read 2026-11-25).** Nine classes call `ExtJsUtils.setExtJsComboByLabel(label, value)` **first** and use native typing only if it throws: `SubLedgerGeneralInformationPanel`, `SubLedgerClassPanel`, `SubLedgerBillingDetailsPanel` (City), `SubLedgerShippingDetailsPanel` (City), `SubLedgerProcurementTab`, `SubLedgerSalesTab`, `SubLedgerFinanceLedgersSubTab`, `SubLedgerFinanceStatutorySubTab`, `SubLedgerFinanceTdsSubTab`. That order is wrong twice: the Ext call bypasses the real picker events, and the `catch` that silently switches to typing (whose ENTER fallback does not verify the value) is a silent substitution. `SubLedgerFooterBase.clickSave` runs `document.activeElement.blur()` by script. The voucher layer is not fully native either: `ExtJsUtils.setExtJsComboByLabel` / `Ext.ComponentQuery` still appear in `APVoucherSubLedgerInformation` (2 places) and `GeneralVoucherExpenseIncomeDetail` (3 places), and several voucher grid openers in `JavascriptExecutorUtils` (`openCellEditorViaClick`, `openFifoRefSiteComboEditor`, `setSubLedgerForRow` and similar) drive cells by script. Treat all of these as **legacy to migrate**; do not copy them.

**How to avoid it in new and migrated code.**
1. Build one shared native `LabeledCombo` (L4, section 4) with the recipe above and use it everywhere; delete the nine `setCombo` copies and their try/catch fallback.
2. Never import `ExtJsUtils.setExtJsComboByLabel/ByName` or `setGridCellValue` from `pages/**` or `flow/**`; mark them `@Deprecated` (or move them to a clearly named legacy class) once nothing calls them.
3. Tab movement through one shared native tab helper (section 4, L1) that clicks and asserts `x-tab-active`.
4. After a migration, re-run only the affected scenarios (smallest run), and check the action trail in the report shows real click/type steps.
5. **Proposed grep gate** (not implemented): `Ext.ComponentQuery|setExtJsCombo|setGridCellValue|startEdit|WindowManager` must have zero hits in `pages/**` and `flow/**` outside an explicit, shrinking legacy allowlist (same idea as `ApiPojoStandardGuardTest`'s baseline).

## 4b. Reusable Finance grid utilities (exist; verified 2026-11-26)
- `TransactLedgersGridUtil` (`com.gsl.pages.pagecomponent.Common.subledger.finance`): the Finance > General Ledger dual grid ("Allow to Transact with these Ledgers" + "Applicable Sites"); entry DTO `TransactLedgerEntry`.
- `TdsGridUtil` (same package): the Finance > TDS header (TDS Applicable, Specify TDS Source via `Combo.select`) and dual grid ("TDS Information" + "Exception Details"); entries `TdsRowEntry`, `TdsExceptionEntry`.
- Labels come from enums, not literals: `CommonButton.ADD_ROW` / `SELECT_SITE` (`scopedLocator(container)`), `SubLedgerSectionTitle` (`com.gsl.pages.enums.master`, 15 constants incl. the Procurement section titles), `SubLedgerGridColumn` (`header()`).
- Both class Javadocs state "zero `store.add` or script injections"; the method bodies were **not audited** here for `Ext.*` use (`TODO(verify)` with the grep gate in 4a).
- Known violation nearby: `SubLedgerFinanceLedgersSubTab` passes the literal `"Ledgers"` to `ExtJsTabs.selectVerticalSubTab` (the General Ledger sub-tab uses `FinanceSubTab.GENERAL_LEDGER.label()`); move it to the enum.

## 5. The two flexibilities
### 5.1 A tab / sub-tab / section exists in one master and not another
Declare a **layout per master in one place** and let every consumer read it.
```java
// proposed shapes
enum SubLedgerTab     { GENERAL("General"), PROCUREMENT("Procurement"), SALES("Sales"),
                        FINANCE("Finance"), PRODUCTION("Production"), USER_DEFINED_FIELDS("User Defined Fields") }
enum FinanceSubTab    { STATUTORY("Statutory"), LEDGERS("Ledgers"), GENERAL_LEDGER("General Ledger"), TDS("TDS") }
record SubLedgerLayout(Set<SubLedgerTab> tabs,
                       Map<SubLedgerTab, Set<SectionId>> sections,        // incl. FinanceSubTab entries
                       Map<SectionId, LayoutMode> modes)                  // e.g. BILLING = VERTICAL_SUBTAB | FLAT_INLINE
// SubLedgerDomain gains:  SubLedgerLayout layout();
```
- **Build only what exists.** `SubLedgerMasterWindow`/`DetailInformation` create only the tabs in `domain.layout().tabs()`. Asking for an absent tab throws `IllegalStateException("Tab PROCUREMENT is not available for CUSTOMER")`; it is never a silent no-op.
- **One source of truth.** The same layout drives (a) the fill flow (loop tabs -> sections -> fields), (b) the `SubLedgerUiSpec` / `SubLedgerUiSpecRegistry` (so tab lists are not declared again as in `VendorUiSpec`), (c) a "what should exist" assertion in the blank-form UI validation.
- **Layout modes, not second classes.** Billing as a vertical sub-tab (Vendor) vs an inline fieldset (Customer, Channel) is `LayoutMode` on one `BillingDetailsPanel`, not two classes. A disabled tab (Channel Procurement) is an *enabled-state expectation* in the spec, not a missing class.
- **Add a master = one `SubLedgerDomain` constant + its layout.** No existing tab class changes.

Example layouts (illustrative, **verify against each master's screens before use**): Vendor = all six tabs and Finance[Statutory, Ledgers, General Ledger, TDS]; Customer = General, Procurement?, Sales, Finance[Statutory, General Ledger, TDS], UDF; Channel = General, Finance[...], UDF. The existing plan doc `docs/modules/master/SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md` section 1.1 is the starting matrix; only Vendor is confirmed by screenshots.

### 5.2 A field that belongs to one form only (e.g. Customer Type on Customer)
Split a section into **common fields** and **domain-specific fields**; declare the domains on the field, not in `if` chains.
```java
// proposed shape
interface FormField { String label(); ControlType type(); Set<SubLedgerDomain> domains();
                      default boolean appliesTo(SubLedgerDomain d) { return domains().isEmpty() || domains().contains(d); } }
enum GeneralField implements FormField {
    CLASS_NAME("Class Name", COMBO), CLASS_TYPE("Class Type", READONLY_TEXT), AR_LEDGER("AR Ledger", COMBO), REMARKS("Remarks", MEMO),   // common: all masters
    CUSTOMER_TYPE("Customer Type", COMBO, Set.of(CUSTOMER)),
    TRANSPORTER("Transporter Name", COMBO, Set.of(VENDOR, CUSTOMER)),
    CHEQUE_LABEL("Cheque Label", TEXT, Set.of(SUB_LEDGER_OTHER, SUB_LEDGER_EMPLOYEE));
}
// Section: void set(FormField f, String value) { require(f.appliesTo(domain)); controlFor(f).set(value); }
```
- **Domains in field enums are data, not behaviour.** Listing `Set.of(CUSTOMER)` on a field constant is allowed because the enum *is* the per-form declaration; generic section classes still must not branch on a concrete domain or DTO (guardrail G12). If the domain sets grow, move them into the `SubLedgerLayout` of each `SubLedgerDomain` constant instead of the field enum.
- **Fail loudly.** Setting `CUSTOMER_TYPE` on a Vendor throws (wrong test data), it is never ignored.
- **Big differences** (the Channel marketplace group) become a small **domain extension panel** composed by the section; do not grow one mixed-bag class (today's `SubLedgerClassPanel`), and do not create a class tree per master.
- **Data side.** The DTO carries a field only for masters it applies to; the fill step iterates the layout and the field enum, and a field with a test-data value that no section consumes is a failure (guardrail: every DTO field is consumed or removed, with a reflection test).
- **Labels live in the enum**, not in Excel or inline strings ([ENUM_AND_LABEL_STANDARDS](ENUM_AND_LABEL_STANDARDS.md)); each panel owns its label enum.

## 6. Packages and names (follow [naming-conventions](../conventions/naming-conventions.md))
> Names below marked (proposed) are not yet in the naming doc; when the first one is implemented, add its row there. Until then the naming doc wins for existing classes: label enums are `<Entity><Purpose>Label` (the proposed `<Section>Field` implementing `FormField` is a design option, not a replacement for existing `*Label` enums), tab/panel classes are `SubLedger<Tab>Tab` / `SubLedger<Section>Panel`.
| Kind | Package | Name pattern |
|---|---|---|
| Window facade | `com.gsl.pages.<Module>.<Area>` | `<Master>Add`, `<Master>ListPage` |
| Generic window/tabs/panels | `com.gsl.pages.pagecomponent.Common.subledger[.<tab>]` | `SubLedger<Tab>Tab`, `SubLedger<Section>Panel`, `SubLedger<Tab><Sub>SubTab` |
| Master-specific extension panel | `com.gsl.pages.pagecomponent.<Module>.<Area>` | `<Master><Section>Extension` |
| Label enums | next to the panel or `com.gsl.pages.enums.<Module>.<Area>` | `<Section>Field` implementing `FormField` |
| Controls | `com.gsl.pages.pagecomponent.Common.controls` (or `com.gsl.utils.Selenium`) | `Labeled<Control>`, `ExtJsGrid` |
| Locators | nested `Loc` class in the owning section/grid | `private static final By` scoped to the window container, label-anchored, no `[n]` |

## 6a. Sample skeleton: copy this shape for the next form (all classes **proposed** unless marked existing)
Worked example: the next master, **Customer**, built from the section 1 map. Reuse what Vendor already has, add only what differs.
```
CustomerAdd (exists, thin)  extends SubLedgerMasterWindow(SubLedgerDomain.CUSTOMER)          // window facade, no locators
 ├─ SubLedgerHeaderPanel                       reuse                                          // Customer ID / Name / Alias (labels from the domain)
 ├─ DetailInformation(layout = CUSTOMER.layout())                                            // builds ONLY the tabs this form has
 │    ├─ GeneralTab
 │    │    ├─ InformationPanel                  reuse
 │    │    ├─ ClassificationPanel               reuse, fields filtered by domain (Customer Type appears here only)
 │    │    └─ BillingDetailsPanel(FLAT_INLINE)  reuse, other layout mode
 │    ├─ SalesTab        CreditSettingsPanel · CreditVerificationPanel   reuse from the Vendor Sales tab
 │    ├─ FinanceTab      Statutory (RegistrationNumbers + BankDetails) · GeneralLedger · TDS    reuse
 │    └─ UdfTab          reuse
 └─ SubLedgerFooterBase                        reuse
```
```java
// 1) layout: the only place that says which tabs/sections this form has (SubLedgerDomain gains layout())
CUSTOMER(... , SubLedgerLayout.of(GENERAL, SALES, FINANCE.with(STATUTORY, GENERAL_LEDGER, TDS), USER_DEFINED_FIELDS)
                               .mode(BILLING, LayoutMode.FLAT_INLINE))

// 2) field enum of ONE section: label, control type, forms it applies to, and (for fixed lists) the contract enum
enum GeneralField implements FormField {
    CLASS_NAME("Class Name", COMBO), AR_LEDGER("AR Ledger", COMBO), REMARKS("Remarks", MEMO),     // common
    CUSTOMER_TYPE("Customer Type", COMBO, Set.of(CUSTOMER));                                       // Customer only
}

// 3) section class: no locators of its own beyond Loc; every fill is a central control with the value passed in
final class ClassificationPanel {
    private final Scope scope; private final SubLedgerDomain domain;
    ClassificationPanel set(GeneralField f, String value) {
        require(f.appliesTo(domain));                                   // wrong field for this form fails loudly
        Combo.of(scope, f.label()).using(TypeAndPick.defaults()).select(value);          // master lookup: string
        return this;
    }
    <E extends Enum<E> & FixedOption> ClassificationPanel set(GeneralField f, E option) {  // fixed list: enum constant
        Combo.of(scope, f.label()).select(option);                      // native, read back, default/contract aware
        return this;
    }
}

// 4) tab coordinator: only chooses and orders sections; opens itself natively and asserts it is active
final class GeneralTab { GeneralTab open() { tabs.select(GENERAL); return this; }   // click label, wait, assert x-tab-active
                         ClassificationPanel classification() { return classification; } }

// 5) fill flow (a per-domain filler, no `if (VENDOR)`): loops layout -> tabs -> sections -> fields from the DTO
for (var tab : domain.layout().tabs()) page.detail().open(tab).fill(data);   // a field with a DTO value nobody consumes fails the test
```
**Sample wiring checklist for the next form (copy into the plan):** (1) screenshots -> catalogue table like section 3; (2) reuse check per section; (3) declare `layout()`; (4) one field enum per new section (domains + contract enum); (5) section/sub-tab/grid classes with nested `Loc` and central controls only ([CENTRAL_FIELD_UTILITY_PLAN](CENTRAL_FIELD_UTILITY_PLAN.md)); (6) tab coordinators; (7) fill-flow wiring in the same change; (8) UI spec + baseline rows + option contracts ([DROPDOWN_OPTION_CONTRACT_GUIDE](DROPDOWN_OPTION_CONTRACT_GUIDE.md)); (9) smallest run, then docs. The existing classes in section 2 (`SubLedgerMasterWindow`, header, footer, tab and panel classes, the `*Add` facades) are the real starting point; the skeleton above shows the target shape, not code that compiles today.

## 7. Recipe: add a master, a tab, a section or a field
1. **Inspect, don't guess:** screenshots + live DOM ([LOCATOR_CREATION_GUIDE](LOCATOR_CREATION_GUIDE.md)); record each section's title, fields, control types, required marks, read-only/disabled states.
2. **Reuse check before writing a class:** is there already a section with these labels (e.g. `DocumentSettingsPanel`, `LogisticsPanel`, Statutory, Billing)? If 70%+ matches, parametrise (label enum / layout mode / extension panel) instead of copying.
3. **Declare the layout** for the master (tabs, sub-tabs, sections, layout modes) in `SubLedgerDomain`/`SubLedgerLayout`.
4. **Declare fields** in the section's label enum with their domains; put master-only fields behind `domains()`.
5. **Write the section/grid class** using L4 controls and a nested `Loc`; no DTO imports; return `this` or the parent for chaining.
6. **Wire it into the flow in the same change** (`SubLedgerSaveFlowSteps` / a per-domain `SubLedgerDomainFiller`, not an `if (VENDOR)`): a panel with no production caller is dead code and is rejected (guardrail: no dead layer).
7. **Register the master in the UI spec registry** and add baseline rows ([UI_VALIDATION_STANDARDS](UI_VALIDATION_STANDARDS.md) section 8).
8. **Verify:** compile; blank-form smoke (open Add, assert the tabs from the layout exist and absent tabs fail loudly); one live fill per new section in the smallest run; check Actual Results and UI Validation nodes.
9. **Docs:** update this guide's catalogue, the module doc, the coverage matrix.

## 8. Anti-patterns
- Generating test data inside a page/component class (e.g. `ItemAddPricing` calling `FakerUtils`): pages receive values; generation belongs to the data source ([FAKE_DATA_GUIDE](../data/FAKE_DATA_GUIDE.md)).
- Building every tab for every master; hiding the tab click inside an accessor; copy-pasting `setCombo`/`setInput`/`switchToTab`.
- A concrete master or DTO imported into a generic panel; `if (domain == VENDOR)` branches in shared classes.
- One mixed-bag class holding every master's fields; one class per master per tab (a Vendor copy of every tab).
- Silently ignoring a field that does not apply; silent defaults in fill steps (`"Company"` as a TDS source, hard-coded PAN "Yes").
- ExtJS calls that drive the UI (`Ext.ComponentQuery` select/`setValue`, `startEdit`, `setGridCellValue`), "Ext first, native on exception" combos, tab or field state set by script (section 4a).
- Unscoped radio/checkbox xpaths (`//label[normalize-space()='Yes']`), positional `[n]`, `Ext.ComponentQuery` state injection.
- A new panel with no caller, or a DTO field nobody consumes.

## 9. Done when
- [ ] The layout of the master is declared once and read by the window, the fill flow and the UI spec.
- [ ] Absent tabs/sections/fields fail loudly; present ones are covered by a blank-form smoke.
- [ ] Every new panel has a production caller in the same change; every DTO field is consumed.
- [ ] Reused sections are parametrised, not copied; labels are in enums; locators are scoped.
- [ ] Native UI only: tabs, combos, checkboxes, grid cells are driven by clicks/keys on DOM xpaths and read back; JS only for passive waits/reads; no `Ext.ComponentQuery` mutation (section 4a).
- [ ] Docs updated (this guide's catalogue and the new-test guide Step 4).

## Source of Truth
`com.gsl.pages.pagecomponent.Common.subledger.*` (window, header, footer, tabs, `general/*`, `finance/*`), `com.gsl.enums.SubLedgerDomain`, `com.gsl.pages.Procurement.Setup.VendorAdd` and the other `*Add` facades, `com.gsl.flow.master.{SubLedgerSaveFlowSteps,SubLedgerDomainFiller}`, `com.gsl.validation.ui.master.{SubLedgerUiSpec,SubLedgerUiSpecRegistry,VendorUiSpec}`, `ExtJsUtils`, `docs/modules/master/SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md`, `docs/review/VENDOR_CREATE_REVIEW_FINDINGS.md`, ten Add Vendor screenshots (2026-11-25).

## Status
Partially Verified: the current-state table was read from the code; every **(proposed)** class, the layout/field-capability model and the L4 controls are a design, not implemented. Other masters' tab/section sets are `TODO(verify)` (only Vendor screens were reviewed). Nothing was run.

## Last Reviewed
2026-11-25

## Known Gaps
No tab/section/field capability data exists in `SubLedgerDomain`; Procurement, Sales, Production and UDF are flat or stubs; grids cannot edit cells; the older sub-ledger plan docs still list `VendorTab`, `VendorFieldLabel` and Procurement panels that do not exist.
