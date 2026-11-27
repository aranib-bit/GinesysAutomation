# Manual Documentation Update Guide for `/docs/`

> **Status 2026-11-26 (reviewed, partially applied):** Section 0 is **already in code** (`CommonButton`, `SubLedgerGridColumn`; `SubLedgerSectionTitle` has 15 constants, more than listed here): do not paste it. Section 2 class names/utilities were applied to `docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md` (sections 3, 4b). Section 1 got a dated note in the architecture plan. Section 3: only the Level 2/3 rule was applied to `docs/data/DATABASE_GUIDELINES.md` 8.1c; its DB column names, `fingl` conditions, `finsl_ou_site` and the 8.5 header date remain **unverified** and were not applied. `PaymentSettingsPanel` was not found on disk.

This document provides the exact markdown diffs, replacement snippets, and architectural enum standards for the user to review and manually paste into the repository documentation in `/docs/`.

---

## 0. Mandatory Rule: Enum-First Locators (Zero Hardcoded String Literals)

Per **`AGENTS.md`** and **`docs/ui/ENUM_AND_LABEL_STANDARDS.md`**:
> Hardcoded UI text (button/field/menu/column labels, popup titles) lives in **Java enums**, never in Excel or inline literals.
> For example, `//span[normalize-space()='Select Site']` is **strictly prohibited** as a literal. The label `"Select Site"` must be sourced directly from `CommonButton.SELECT_SITE.label()` or `CommonButton.SELECT_SITE.scopedLocator(container)`.

### 0.1 Button & Toolbar Enum (`CommonButton.java`) Additions
File: [`src/main/java/com/gsl/pages/enums/CommonButton.java`](file:///d:/SeleniumAutomationTesting/IdeaProjects/SeleniumFramework3.141_NEW/src/main/java/com/gsl/pages/enums/CommonButton.java)
```java
    // ── Popup action buttons ──────────────────────────────────────────────────
    POPULATE   ("Populate"),

    // ── Grid & Form Action Buttons ───────────────────────────────────────────
    ADD_ROW    ("Add Row"),
    SELECT_SITE("Select Site"),
    SAVE       ("Save"),
    CLOSE      ("Close");
```

### 0.2 Panel & Section Titles Enum (`SubLedgerSectionTitle.java`)
Location: `com.gsl.pages.enums.master.SubLedgerSectionTitle`
```java
public enum SubLedgerSectionTitle {
    ALLOW_TRANSACT_WITH_LEDGERS("Allow to Transact with these Ledgers"),
    APPLICABLE_SITES           ("Applicable Sites"),
    TDS_INFORMATION            ("TDS Information"),
    EXCEPTION_DETAILS          ("Exception Details"),
    REGISTRATION_NUMBERS       ("Registration Numbers"),
    BANK_DETAILS               ("Bank Details"),
    PURCHASE_LEDGERS           ("Purchase Ledgers"),
    BILLING_DETAILS            ("Billing Details"),
    SHIPPING_DETAILS           ("Shipping Details");

    private final String label;
    SubLedgerSectionTitle(String label) { this.label = label; }
    public String label() { return label; }
}
```

### 0.3 Grid Column Headers Enum (`SubLedgerGridColumn.java`)
Location: `com.gsl.pages.enums.master.SubLedgerGridColumn`
```java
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
}
```

---

## 1. Target Document: `docs/modules/master/SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md`

- **File Path**: [`docs/modules/master/SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md`](file:///d:/SeleniumAutomationTesting/IdeaProjects/SeleniumFramework3.141_NEW/docs/modules/master/SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md)
- **Target Section**: Section 2.1 Tab Coordinators & Granular Sub-Components (around lines 154–188)

### Target Content to Replace
```markdown
### 2.1 Tab Coordinators & Granular Sub-Components

#### General Tab (`SubLedgerGeneralTab`)
- **`SubLedgerGeneralInformationPanel`**: Company Type (`companytype`), Industry Type (`industrytype`).
- **`SubLedgerClassPanel`**:
  - Class Name (`clscode`), Class Type (`clstype`), AR/AP Ledger (`glcode`).
  - Transporter Name, Mode of Operations (for Customer).
  - Omnichannel Settings (for Channel): `Is Marketplace` (Radio: Yes/No), `Recalculate Tax` (Radio: Yes/No), `Allow ERP to generate auto GST doc number?:` (Radio: Yes/No), `Marketplace Channel Code`.
  - Cheque Label, PAN Details, GST Details (Category, GSTIN, State) for Sub Ledger Other and Employee.
  - Remarks.
- **`SubLedgerBillingDetailsPanel`**:
  - Dual-mode architecture supporting both vertical sub-tab navigation (Vendor, Other, Employee) and flat inline fieldset rendering (Customer, Channel).
  - Contact Person (Name, Mobile No), Address, City, Std Code, District, State, Pin code, Country, Office Phone Nos (1, 2, 3), Fax, Residence No, Email ID, Alternative Email, Website.
- **`SubLedgerShippingDetailsPanel`**:
  - Shipping address entries, Copy-from-Billing toggle.

#### Procurement Tab (`SubLedgerProcurementTab`)
- Composes Document Settings (Purchase Form, Tax Region, Trade Group, Purchase Term, Currency), Item Settings, Price Settings, Order Settings, Payment Settings, and Logistics Settings.

#### Sales Tab (`SubLedgerSalesTab`)
- Composes Document Settings (Trade Group, Sales Term, Price List), Agent Settings, Credit Settings (Credit Rating, Due Date Days, Credit Limit, Tolerance %), and Logistics Settings.

#### Finance Tab (`SubLedgerFinanceTab`)
- **`SubLedgerFinanceStatutorySubTab`**:
  - Registration Numbers: `PAN Available` (Yes/No), `PAN No`, `CIN No`, `GST Category`, `GST Identification No` (GSTIN) + Dated, `GST State`, `Taxpayer Type`, `GSTIN Status`, `Verified On`.
  - Bank Details: `Bank Name`, `Account No`, `MICR Code`, `IFSC Code`, `RTGS Code`, `Cheque Label`.
- **`SubLedgerFinanceLedgersSubTab`**: Default Purchase Ledger, Purchase Return Ledger.
- **`SubLedgerFinanceGeneralLedgerSubTab`**: Transact Ledgers grid, Applicable Sites grid.
- **`SubLedgerFinanceTdsSubTab`**: TDS Applicable (Yes/No), TDS Source, Exceptions grid (Section Code e.g. `194Q`, Organization Unit, Certificate No, Date From/To, Concessional Rate / Limit).
```

### Exact Replacement Content
```markdown
### 2.1 Tab Coordinators & Granular Sub-Components

#### General Tab (`SubLedgerGeneralTab`)
- **`SubLedgerGeneralInformationPanel`**: Company Type (`companytype`), Industry Type (`industrytype`), Product Type (`product`), Brand Name (`brand`), Director/Owner Name (`slowner`).
- **`SubLedgerClassPanel`**:
  - Class Name (`clscode`), Class Type (`clstype`), AR/AP Ledger (`glcode`).
  - `Transporter Name` dropdown combo (`transporter_slcode`).
  - Mode of Operations (for Customer).
  - Omnichannel Settings (for Channel): `Is Marketplace` (Radio: Yes/No), `Recalculate Tax` (Radio: Yes/No), `Allow ERP to generate auto GST doc number?:` (Radio: Yes/No), `Marketplace Channel Code`.
  - Cheque Label, PAN Details, GST Details (Category, GSTIN, State) for Sub Ledger Other and Employee.
  - Remarks (`rem`).
- **`SubLedgerBillingDetailsPanel`**:
  - Dual-mode architecture supporting both vertical sub-tab navigation (Vendor, Other, Employee) and flat inline fieldset rendering (Customer, Channel).
  - Primary contact: Contact Person (`bcp`), Mobile No (`bfx2` / `bmobile`), Address (`baddr`), City (`bctname` / `bcity`), District (`bdist`), Pin code (`bpin`), Country (`India`).
  - Secondary communication lines: Phone Office 1 (`bphone1`), `Office No. 2` (`bphone2`), `Office No. 3` (`bphone3`), `Residence No.` (`res_phone`), `Fax No.` (`bfx1`), Email ID (`bemail`), `Alternative email id` (`bemail2`), Website (`bwebsite`).
- **`SubLedgerShippingDetailsPanel`**:
  - Shipping address entries, Copy-from-Billing toggle (`shippingSameAsBilling`).

#### Procurement Tab (`SubLedgerProcurementTab`)
- **Document Settings**: Tax Region (`admcmptax_code`), Trade Group (`fintradegrp_code`), Purchase Term (`purtermmain_code`), Purchase Form (`purformcode`), Due Date Basis (`due_date_basis`), Allow Consignment Purchase (`whether_consignment`).
- **Item Settings**: RSP Markup % (`default_markup`), RSP Round Off (`round_off_markup`), in Multiples of (`limit`), WSP Markup % (`default_markup_wsp`), WSP Round Off (`round_off_markup_wsp`), in Multiples of (`limit_wsp`).
- **Price Settings**: Populate Item Basic Price (`pricetype`), Apply %, Markdown on Item, Round Off, in Multiples of.
- **Order Settings**: `Purchase Order Booking Currency` (`po_curr_code`), Deliver the Order within days (`pur_duedays`), Buffer Time Allowed days (`pur_delivery_buffer_days`), Purchase Order Limit (`po_order_limit`).
- **Incoming Logistics**: Logistics Applicable (`lgt_appl`), Gate Entry Applicable (`gatein_appl`), `Enable Bale wise Quantity` (`bale_wise_qty`).
- **Payment Settings**: `Allow Cash Discount in AP Voucher, on full payment of Purchase Invoice.` (`allow_cash_discount`).

#### Sales Tab (`SubLedgerSalesTab`)
- Dynamically enabled based on classification type (`admcls.clstype = 'C'` Customer, `'D'`/`'H'` Channel; disabled for `'S'` Vendor/Supplier).
- Composes Document Settings (Trade Group, Sales Term, Sales Form, `Price List Name`), Agent Details (`Agent Name`, `Commission %`), Credit Settings (`Credit Rating`, `Invoice Due Date considered from [ ] days`, `Interest Charged for delayed payment %`), Credit Verification (`Credit Rule violation depends on`, `Invoice Credit Limit`, `Tolerance %`, `No. of days for Overdue Date`, `Overdue Amount`), and Outgoing Logistics (`Logistics Applicable`).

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

## 2. Target Document: `docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md`

- **File Path**: [`docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md`](file:///d:/SeleniumAutomationTesting/IdeaProjects/SeleniumFramework3.141_NEW/docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md)
- **Target Section**: Section 3 (lines 65–80) and Section 4 (lines 83–89)

### Target Content to Replace in Section 3
```markdown
| General | **General**: Class Name*, Class Type (read-only), AR Ledger*, Transporter Name, Remarks | split `ClassificationPanel` (proposed; common) + per-master extras | common All; extras per master |
| General > Billing Details | Contact Person Name*/Mobile*, Address, City, Std Code, District, State, Pin, Country, Phone Office 1-3, Fax, Residence, Email, Alt email, Website | `SubLedgerBillingDetailsPanel` | All (layout vertical vs inline, see 5.1) |
| Procurement | **Item Settings** (RSP/WSP markup %, round-off mode, multiples), **Price Settings** (populate basic price, apply %, markdown on, round off), **Order Settings** (PO booking currency, deliver within days, buffer days, PO limit), **Payment Settings** (allow cash discount), **Document Settings** (Tax Region, Trade Group, Purchase Term, Purchase Form, Due Date Basis, Allow Consignment Purchase), **Incoming Logistics** (Logistics, Gate Entry applicable) | `ItemSettingsPanel`, `PriceSettingsPanel`, `OrderSettingsPanel`, `PaymentSettingsPanel`, `DocumentSettingsPanel`, `LogisticsPanel` (all proposed) | V (Customer/Channel: verify) |
| Finance > Statutory | **Registration Numbers** (PAN Available radio, PAN*, CIN, GST Category*, GSTIN, GST State, Taxpayer type, GSTIN status, Verified On, Transporter ID, VAT/CST/Excise/Service Tax with Dated, Service Tax Category, SSI, Micro & Small), **Bank Details** (Bank, Account, MICR, IFSC, RTGS, Cheque Label) | `SubLedgerFinanceStatutorySubTab` -> split `RegistrationNumbersPanel` + `BankDetailsPanel` (proposed) | All |
| Finance > Ledgers | Purchase Ledger, Purchase Return Ledger | `SubLedgerFinanceLedgersSubTab` | V |
| Finance > General Ledger | grids "Allow to Transact with these Ledgers" and "Applicable Sites" (Add Row, Select Site, search, clear filter) | `SubLedgerFinanceGeneralLedgerSubTab` + `ExtJsGrid` (proposed) | All |
| Finance > TDS | TDS Applicable, Specify TDS Source, grid TDS Information (OU, TDS Name, Section), grid Exception Details (Date From/To, Certificate No, Max Limit, TDS Rate) | `SubLedgerFinanceTdsSubTab` + `ExtJsGrid` | All |
```

### Exact Replacement Content for Section 3
```markdown
| General | **General**: Class Name*, Class Type (read-only), AR Ledger*, Transporter Name, Remarks | `ClassificationPanel` / `SubLedgerClassPanel` | common All; extras per master |
| General > Billing Details | Contact Person Name*/Mobile*, Address, City, Std Code, District, State, Pin, Country, Phone Office 1-3, Fax, Residence, Email, Alt email, Website | `SubLedgerBillingDetailsPanel` | All (layout vertical vs inline, see 5.1) |
| Procurement | **Item Settings** (RSP/WSP markup %, round-off mode, multiples), **Price Settings** (populate basic price, apply %, markdown on, round off), **Order Settings** (PO booking currency, deliver within days, buffer days, PO limit), **Payment Settings** (allow cash discount), **Document Settings** (Tax Region, Trade Group, Purchase Term, Purchase Form, Due Date Basis, Allow Consignment Purchase), **Incoming Logistics** (Logistics, Gate Entry, Bale-wise qty) | `ItemSettingsPanel`, `PriceSettingsPanel`, `OrderSettingsPanel`, `PaymentSettingsPanel`, `DocumentSettingsPanel`, `IncomingLogisticsPanel` | V (Customer/Channel: verify) |
| Finance > Statutory | **Registration Numbers** (PAN Available radio, PAN*, CIN, GST Category*, GSTIN + Dated, GST State, Taxpayer type, GSTIN status + Verified On, Transporter ID, VAT/CST/Excise/Service Tax with Dated, Service Tax Category, SSI), **Bank Details** (Bank, Account, MICR, IFSC, RTGS, Cheque Label) | `SubLedgerFinanceStatutorySubTab` (`RegistrationNumbersPanel` + `BankDetailsPanel`) | All |
| Finance > Ledgers | Purchase Ledger, Purchase Return Ledger | `SubLedgerFinanceLedgersSubTab` | V |
| Finance > General Ledger | Grids "Allow to Transact with these Ledgers" (Add Row, combo edit, Extinct) and "Applicable Sites" (Select Site modal, site list, Extinct) | `SubLedgerFinanceGeneralLedgerSubTab` + `TransactLedgersGridUtil` | All |
| Finance > TDS | TDS Applicable, Specify TDS Source, grid "TDS Information" (Add Row, OU, TDS Name, Section), grid "Exception Details" (Add Row, Date From/To, Certificate No, Max Limit, TDS Rate) | `SubLedgerFinanceTdsSubTab` + `TdsGridUtil` | All |
```

### Exact Addition for Section 4 (L4 controls & Reusable Grid Utilities)
Append the following specifications to Section 4:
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

## 3. Target Document: `docs/data/DATABASE_GUIDELINES.md`

- **File Path**: [`docs/data/DATABASE_GUIDELINES.md`](file:///d:/SeleniumAutomationTesting/IdeaProjects/SeleniumFramework3.141_NEW/docs/data/DATABASE_GUIDELINES.md)
- **Target Section**: Section 8.1 / 8.5 Master sub-ledger (`finsl`) table validation

### Target Content to Update in Section 8.1 (around lines 80–84)
Add explicit Level 2 and Level 3 validation rules for child tables and secondary fields:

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

### Target Content to Update in Section 8.5
Update the inventory of confirmed tables and columns:
```markdown
### 8.5 Master sub-ledger (`finsl`) tables - verified on clone-staging (clone-idealdb, read-only probe 2026-11-20 / live run 2026-11-26)
- **Core Entities**:
  - `finsl`: Master table storing header, contact, billing, procurement, statutory, and bank details.
  - `finsl_gl`: Sub-Ledger → Allowed General Ledgers link (`code`, `slcode`, `glcode`, `ext`).
  - `finsl_gl_site`: Per-(Sub Ledger, GL) site narrowing (`code`, `finsl_gl_code`, `admsite_code`, `ext`).
  - `finsl_ou` & `finsl_ou_site`: OU-scoped configuration and site mappings.
  - `fintds_exception`: Concessional TDS certificates and rate limits per section/party.
- **Audit Tables (`aud2_*`)**:
  - `aud2_finsl`: Shadow audit trail recording `transaction_id`, `action = 'INSERT'`, `action_subtype = 'NEW'`, and full column diffs.
  - `aud2_transaction`: Provides transaction timestamp compared against UI save timestamp within `db.creation.tolerance`.
```
