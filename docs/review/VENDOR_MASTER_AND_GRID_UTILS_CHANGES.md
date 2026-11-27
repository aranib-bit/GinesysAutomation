# Architectural Changes & Manual Documentation Guide: Vendor Master & Reusable Finance Grid Utilities

> **Summary:** Implementation of comprehensive field coverage across all active tabs for Vendor Master creation in Ginesys ERP (`clone-staging`), decoupling reusable dual-grid workflows into `TransactLedgersGridUtil` and `TdsGridUtil`, and enforcing 100% Enum-First locators with zero hardcoded string literals.

---

## 1. Executive Summary & Design Principles

### 1.1 Strict Enum-First Locator Standard (Zero Hardcoded String Literals)
Per **`AGENTS.md`** and **`docs/ui/ENUM_AND_LABEL_STANDARDS.md`**:
- Hardcoded UI text (button labels, section headers, column titles, field labels, modal window titles) **lives in typed Java enums**, never in Excel and never as inline string literals.
- For example, `//span[normalize-space()='Select Site']` is **strictly prohibited**. The string `"Select Site"` must be sourced directly from `CommonButton.SELECT_SITE.label()` or `CommonButton.SELECT_SITE.scopedLocator(container)`.
- All section titles (e.g. `"Allow to Transact with these Ledgers"`, `"Applicable Sites"`, `"TDS Information"`, `"Exception Details"`) are sourced from `SubLedgerSectionTitle`.
- All grid column headers (e.g. `"General Ledger Name"`, `"Site Name"`, `"TDS Name"`, `"Date From"`) are sourced from `SubLedgerGridColumn`.
- All input/combo/date field labels are sourced from `SubLedgerFieldLabel`.

### 1.2 Reusable Dual-Grid Utilities
Two common multi-grid workflows in Ginesys ERP have been extracted into reusable utilities so they can be consumed across all master screens (Vendor, Customer, Sub-Ledger Other, Employee, Channel) and voucher entry screens:
1. **`TransactLedgersGridUtil`**: Encapsulates the master-slave workflow for "Allow to Transact with these Ledgers" (master grid) and "Applicable Sites" (slave grid via `Select Site` modal dialog).
2. **`TdsGridUtil`**: Encapsulates the master-slave workflow for "TDS Information" (master grid) and "Exception Details" (slave grid).

---

## 2. Java Source Code Changes

### 2.1 Enum Enhancements

#### `src/main/java/com/gsl/pages/enums/CommonButton.java`
Added button constants for grid and modal operations:
```java
    // ── Popup action buttons ──────────────────────────────────────────────────
    POPULATE   ("Populate"),

    // ── Grid & Form Action Buttons ───────────────────────────────────────────
    ADD_ROW    ("Add Row"),
    SELECT_SITE("Select Site"),
    SAVE       ("Save"),
    CLOSE      ("Close");
```

#### `src/main/java/com/gsl/pages/enums/master/SubLedgerSectionTitle.java` (New File)
Created typed enum for all fieldset and panel titles across Sub-Ledger screens:
```java
package com.gsl.pages.enums.master;

public enum SubLedgerSectionTitle {
    ALLOW_TRANSACT_WITH_LEDGERS("Allow to Transact with these Ledgers"),
    APPLICABLE_SITES           ("Applicable Sites"),
    TDS_INFORMATION            ("TDS Information"),
    EXCEPTION_DETAILS          ("Exception Details"),
    REGISTRATION_NUMBERS       ("Registration Numbers"),
    BANK_DETAILS               ("Bank Details"),
    PURCHASE_LEDGERS           ("Purchase Ledgers"),
    BILLING_DETAILS            ("Billing Details"),
    SHIPPING_DETAILS           ("Shipping Details"),
    ITEM_SETTINGS              ("Item Settings"),
    PRICE_SETTINGS             ("Price Settings"),
    ORDER_SETTINGS             ("Order Settings"),
    PAYMENT_SETTINGS           ("Payment Settings"),
    DOCUMENT_SETTINGS          ("Document Settings"),
    INCOMING_LOGISTICS         ("Incoming Logistics");

    private final String label;
    SubLedgerSectionTitle(String label) { this.label = label; }
    public String label() { return label; }
}
```

#### `src/main/java/com/gsl/pages/enums/master/SubLedgerGridColumn.java` (New File)
Created typed enum for grid column headers:
```java
package com.gsl.pages.enums.master;

public enum SubLedgerGridColumn {
    GENERAL_LEDGER_NAME("General Ledger Name"),
    EXTINCT            ("Extinct"),
    SITE_NAME          ("Site Name"),
    SITE_TYPE          ("Site Type"),
    OU_NAME            ("OU Name"),
    ORGANIZATION_UNIT  ("Organization Unit"),
    TDS_NAME           ("TDS Name"),
    SECTION            ("Section"),
    DATE_FROM          ("Date From"),
    DATE_TO            ("Date To"),
    CERTIFICATE_NO     ("Certificate No."),
    MAX_LIMIT          ("Max Limit"),
    TDS_RATE           ("TDS Rate");

    private final String header;
    SubLedgerGridColumn(String header) { this.header = header; }
    public String header() { return header; }
    public String label() { return header; }
}
```

#### `src/main/java/com/gsl/pages/enums/master/SubLedgerFieldLabel.java` (New File)
Created centralized enum providing labels for all 58+ fields across Sub-Ledger tabs.

---

### 2.2 Reusable Grid Utilities

#### `src/main/java/com/gsl/pages/pagecomponent/Common/subledger/finance/TransactLedgersGridUtil.java` (New File)
- **Master Grid**: Clicks `Add Row` (`CommonButton.ADD_ROW`), opens cell editor for `General Ledger Name`, types ledger name, selects boundlist option, and toggles `Extinct` checkbox if requested.
- **Slave Grid (`Select Site` Modal Dialog)**:
  - Clicks `Select Site` button (`CommonButton.SELECT_SITE`).
  - Scopes to modal popup titled `CommonButton.SELECT_SITE.label()`.
  - **Column-Aware Row Selection**: Evaluates `td[2]` (`Site Name`) to distinguish rows with 100% precision. Resolves the bug where Row 1 (`AFFIFA 1`) had `OU Name` = `Hena Embroidery`, which previously caused a naive search for `Hena Embroidery` to falsely toggle Row 1 a second time (unchecking it).
  - **Native Checkbox Interaction**: Toggles `.x-grid-row-checker` within `td[1]`, verifies row selection state (`x-grid-item-selected`), and commits via `CommonButton.POPULATE.scopedLocator(modalXpath)`.
  - Reused in: `SubLedgerFinanceGeneralLedgerSubTab` across all Sub-Ledger types (Vendor, Customer, Other, Employee, Channel).

#### `src/main/java/com/gsl/pages/pagecomponent/Common/subledger/finance/TdsGridUtil.java` (New File)
- **Header Controls**: Toggles `TDS Applicable` checkbox (`SubLedgerFieldLabel.TDS_APPLICABLE`) and selects `Specify TDS Source:` combo (`SubLedgerFieldLabel.SPECIFY_TDS_SOURCE`).
- **Master Grid (TDS Information)**: Clicks `Add Row` (`CommonButton.ADD_ROW`), opens `TDS Name` combo editor (`SubLedgerGridColumn.TDS_NAME`), commits option, and asserts auto-populated `Section` code.
- **Slave Grid (Exception Details)**: Selects parent TDS row, clicks `Add Row` in Exception Details panel (`SubLedgerSectionTitle.EXCEPTION_DETAILS`), and fills `Date From`, `Date To`, `Certificate No.`, `Max Limit`, and `TDS Rate`.
- Reused in: `SubLedgerFinanceTdsSubTab` across all Sub-Ledger types.

---

## 3. Manual Documentation Update Guide for `/docs/`

Please review and manually update the following files in the `/docs/` directory:

### 3.1 Update File: `docs/modules/master/SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md`
**Location**: Section 2.1 Tab Coordinators & Granular Sub-Components (around line 144)

**Replace the Finance Tab section with:**
```markdown
#### Finance Tab (`SubLedgerFinanceTab`)
- **`SubLedgerFinanceStatutorySubTab`**:
  - Registration Numbers: `PAN Available` (Radio: Yes/No), `PAN No` (`pan`), `CIN No` (`cinno`), `GST Category` (`cp_category_code`), `GST Identification No` (`cp_gstin_no`) + `Dated` picker (`gstin_date`), `GST State` (`cp_gstin_state_code`), `Taxpayer type`, `GSTIN Status` (`gstin_status`) + `Verified On:` date (`gstin_verified_on`), `Transporter ID:` (`transporter_id`).
  - Dated Statutory Registrations: `VAT No.` + `Dated`, `CST No.` + `Dated`, `Excise No.` + `Dated`, `Service Tax No.` + `Dated`, `Service Tax Category:` dropdown, `SSI No.:` text.
  - Bank Details: `Bank Name` (`bankname`), `Account No` (`bankaccountno`), `MICR Code` (`bankmicrcode`), `IFSC Code` (`bankifccode`), `RTGS Code` (`bankrtgscode`), `Cheque Label` (`chqlabel`).
- **`SubLedgerFinanceLedgersSubTab`**: Default Purchase Ledger (`purchase_glcode`), `Purchase Return Ledger` (`pur_ret_glcode`).
- **`SubLedgerFinanceGeneralLedgerSubTab`**:
  - Implemented via reusable utility **`TransactLedgersGridUtil`** (`com.gsl.pages.pagecomponent.Common.subledger.finance.TransactLedgersGridUtil`).
  - Button and panel labels resolved via enums `CommonButton.ADD_ROW`, `CommonButton.SELECT_SITE`, and `SubLedgerSectionTitle.ALLOW_TRANSACT_WITH_LEDGERS`.
  - Left Grid (*Allow to Transact with these Ledgers*): Native `Add Row`, `General Ledger Name` combo cell editor (`finsl_gl.glcode`), `Extinct` checkbox toggle (`finsl_gl.ext`).
  - Right Grid (*Applicable Sites*): Green `Select Site` button opens the modal site-picker dialog; supports multi-site selection, site table verification, and `Extinct` toggle (`finsl_gl_site.admsite_code`, `ext`).
  - Reused across Vendor (`clstype = 'S'`), Sub Ledger Other (`'O'`), Employee (`'E'`), Customer (`'C'`), and GL Setup.
- **`SubLedgerFinanceTdsSubTab`**:
  - Implemented via reusable utility **`TdsGridUtil`** (`com.gsl.pages.pagecomponent.Common.subledger.finance.TdsGridUtil`).
  - Header: `TDS Applicable` checkbox (`finsl.tds_app`), `Specify TDS Source:` combo (`finsl.tdssrccode`).
  - Left Grid (*TDS Information*): Native `Add Row`, `Organization Unit` cell editor (`admou_code`), `TDS Name` combo editor (`tds_name`), auto-resolved `Section` code (`tds_section` e.g. `194I`, `194Q`).
  - Right Grid (*Exception Details*): Dependent on selected TDS Information row. Native `Add Row`, `Date From`/`Date To` pickers, `Certificate No.` text, `Max Limit` numeric, `TDS Rate` percentage (`fintds_exception`).
  - Reused across Vendor, Sub Ledger Other, Employee, and Procurement/Finance screens.
```

---

### 3.2 Update File: `docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md`
**Location**: Section 3 (lines 173–180) and Section 4 (L4 controls)

**Replace the Finance entries in Section 3 Table with:**
```markdown
| Finance > Statutory | **Registration Numbers** (PAN Available radio, PAN*, CIN, GST Category*, GSTIN + Dated, GST State, Taxpayer type, GSTIN status + Verified On, Transporter ID, VAT/CST/Excise/Service Tax with Dated, Service Tax Category, SSI), **Bank Details** (Bank, Account, MICR, IFSC, RTGS, Cheque Label) | `SubLedgerFinanceStatutorySubTab` (`RegistrationNumbersPanel` + `BankDetailsPanel`) | All |
| Finance > Ledgers | Purchase Ledger, Purchase Return Ledger | `SubLedgerFinanceLedgersSubTab` | V |
| Finance > General Ledger | Grids "Allow to Transact with these Ledgers" (Add Row, combo edit, Extinct) and "Applicable Sites" (Select Site modal, site list, Extinct) | `SubLedgerFinanceGeneralLedgerSubTab` + `TransactLedgersGridUtil` | All |
| Finance > TDS | TDS Applicable, Specify TDS Source, grid "TDS Information" (Add Row, OU, TDS Name, Section), grid "Exception Details" (Add Row, Date From/To, Certificate No, Max Limit, TDS Rate) | `SubLedgerFinanceTdsSubTab` + `TdsGridUtil` | All |
```

**Append to Section 4 (Reusable Finance Grid Utilities):**
```markdown
### Reusable Finance Grid Utilities (Dual-Grid Pattern)
1. **`TransactLedgersGridUtil` (`com.gsl.pages.pagecomponent.Common.subledger.finance.TransactLedgersGridUtil`)**:
   - Encapsulates the master-slave grid workflow on `Finance > General Ledger`.
   - Locators strictly built from enums:
     - `CommonButton.ADD_ROW.scopedLocator(panelScope)`
     - `CommonButton.SELECT_SITE.scopedLocator(panelScope)`
     - `SubLedgerSectionTitle.ALLOW_TRANSACT_WITH_LEDGERS.label()`
     - `SubLedgerSectionTitle.APPLICABLE_SITES.label()`
     - `SubLedgerGridColumn.GENERAL_LEDGER_NAME.header()`, `EXTINCT.header()`, `SITE_NAME.header()`, etc.
   - Master Grid (*Allow to Transact with these Ledgers*): Clicks native `Add Row` button, activates inline cell editor for `General Ledger Name`, types search query, clicks boundlist option, asserts committed value, and handles `Extinct` checkbox toggle.
   - Slave Grid (*Applicable Sites*): Clicks `Select Site` button, handles the ExtJS modal dialog (`x-window`) via native filtering, multi-checkbox selection, and OK confirmation, then asserts assigned sites render in the right grid.
   - Completely native: zero `store.add({})` or `setGridCellValue` script injections.

2. **`TdsGridUtil` (`com.gsl.pages.pagecomponent.Common.subledger.finance.TdsGridUtil`)**:
   - Encapsulates the master-slave grid workflow on `Finance > TDS`.
   - Locators strictly built from enums:
     - `CommonButton.ADD_ROW.scopedLocator(panelScope)`
     - `SubLedgerSectionTitle.TDS_INFORMATION.label()`
     - `SubLedgerSectionTitle.EXCEPTION_DETAILS.label()`
     - `SubLedgerGridColumn.ORGANIZATION_UNIT.header()`, `TDS_NAME.header()`, `SECTION.header()`, `DATE_FROM.header()`, `DATE_TO.header()`, etc.
   - Header Controls: Toggles `TDS Applicable` native checkbox and selects `Specify TDS Source:` via `Combo`.
   - Master Grid (*TDS Information*): Clicks native `Add Row`, selects `Organization Unit` cell editor, selects `TDS Name` dropdown combo, and asserts auto-populated `Section` code.
   - Slave Grid (*Exception Details*): Selects parent TDS row, clicks native `Add Row` in Exception panel, fills `Date From`, `Date To` (date pickers/inputs), `Certificate No.`, `Max Limit`, and `TDS Rate`.
```

---

### 3.3 Update File: `docs/data/DATABASE_GUIDELINES.md`
**Location**: Section 8.1 / 8.5 Master sub-ledger (`finsl`) table validation

**Add Level 2 and Level 3 assertions:**
```markdown
- **Level 2 (Parent GL & Child Table Linkage Verification)**:
  - `fingl`: Parent GL lookup (`glcode`), asserts `type = 'L'` and `slapp = 'Y'`.
  - `finsl_gl`: Asserts rows created in `finsl_gl` for each ledger added in "Allow to Transact with these Ledgers" (`slcode`, `glcode`, `ext = 'N'`).
  - `finsl_gl_site`: Asserts child rows created in `finsl_gl_site` for each site mapped to the `finsl_gl` entry (`finsl_gl_code`, `admsite_code`, `ext = 'N'`).

- **Level 3 (Domain Settings & Secondary Attributes on `finsl`)**:
  - Procurement domain fields: `pur_duedays`, `pur_delivery_buffer_days`, `default_markup`, `default_markup_wsp`, `whether_consignment`, `lgt_appl`, `gatein_appl`, `po_order_limit`, `due_date_basis`, `fintradegrp_code`, `purtermmain_code`, `admcmptax_code`.
  - Secondary communication fields: `bphone2` (Office No. 2), `bphone3` (Office No. 3), `res_phone` (Residence No), `bfx1` (Fax No), `bemail2` (Alternative email).
  - Secondary procurement attributes: `po_curr_code` (Currency), `bale_wise_qty` (Bale-wise qty), `allow_cash_discount` (Cash discount).
  - TDS Configuration: `finsl.tds_app = 'Y'`, `finsl.tdssrccode`, and child rows in `fintds_exception` / `finsl_ou`.
```

---

## 4. L2/L3 Refactoring, Dependent Fields & Faker Integration (2026-11-26)

### 4.1 L2 Tab / L3 Section Hierarchy (`PAGE_COMPONENT_OBJECT_GUIDE.md`)
- **`SubLedgerProcurementTab`** (L2) now composes `PaymentSettingsPanel` (L3, owns `DependentFieldRule.CASH_DISCOUNT`), `DocumentSettingsPanel` (reusable across Procurement & Sales), `ItemSettingsPanel`, `PriceSettingsPanel`, `OrderSettingsPanel`, and `IncomingLogisticsPanel`.
- **`SubLedgerSalesTab`** (L2) refactored to zero field `Loc`s, composing `DocumentSettingsPanel`, `AgentDetailsPanel`, `CreditSettingsPanel`, `CreditVerificationPanel`, and `LogisticsPanel` (shared Outgoing/Incoming logistics).
- **`SubLedgerProductionTab`** (L2) refactored to zero field `Loc`s, delegating to `ManufacturingSettingsPanel` (L3).
- **`RegistrationNumbersPanel`** (L3) removed positional `//input[1]` xpaths; added `Dated` fields (`setGstinDate`, `setVatDate`, `setCstDate`, `setExciseDate`, `setServiceTaxDate`) and `setMicroSmallEstdNo`.
- **`SubLedgerDomainFiller`** uses an `EnumMap<SubLedgerDomain, SubLedgerDomainFiller>` registry instead of `if (domain == VENDOR)`.

### 4.2 `FixedOption` Enums & Combo-Driven `DependentFieldRule`
- Added `FixedOption` enums in `com.gsl.pages.enums.master`: `PopulateBasicPriceOption`, `MarkdownOnItemOption`, `CreditRuleViolationOption`, `OverdueActionOption`, `GstCategoryOption`, and `FormField`.
- Extended `DependentFieldRule` with `Kind.COMBO`, `Kind.DATE`, and `ComboRule` (`CREDIT_VERIFICATION`, `PRICE_SETTINGS`, `GST_REGISTRATION`); updated `DependentFieldPanel` with `isFieldEnabled` and `assertChildEnabledState`.

### 4.3 `FAKE_DATA_GUIDE.md` Integration
- Added generic `FakerUtils.randomPrefixedCode(prefix, digitCount, maxLength)` and `FakerUtils.randomRecentDate(maxDaysBack)`.
- `VendorTemplateLoader.positiveFullProcurement` now uses `PartyDataFactory.generator().next(Completeness.FULL)` + `FakerUtils` for free-form/identifier fields, while `DbVendorDataSource.fetchLiveDbRefs()` resolves master lookups (`transporterName`, `poCurrency`, `purchaseReturnGlName`, etc.) from DB.
