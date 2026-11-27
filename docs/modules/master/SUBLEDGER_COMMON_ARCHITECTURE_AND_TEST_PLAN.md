# Sub-Ledger Common Architecture & Test Automation Blueprint (Revised)

> **Status update 2026-11-24 (added by the AI-docs pass; original text below left intact):** several items below marked *Planned* or *not on disk* now exist on disk (not run live): `SubLedgerActualResultsHolder`, `SubLedgerActualResultsLogger` and `SubLedgerDomainReporter` (`com.gsl.reports.master`, reporter registered in `TestListener.onStart`); `SubLedgerUiSpec`, `SubLedgerUiSpecRegistry`, `SubLedgerUiValidationStage`; `SubLedgerPersistenceMapFactory`, `SubLedgerDocumentContextResolver`, `SubLedgerCreateChangeSets` and the `aud2_finsl` Level 4 check; Customer/Channel/Other/Employee tests, data sources and suites. `VendorTab`, `VendorFieldLabel` and the `VendorProcurement*Panel` classes listed in the source inventory below **do not exist** in the code (removed as dead code, VR-10); the current page layer and the recommended reusable breakdown are in [PAGE_COMPONENT_OBJECT_GUIDE](../../ui/PAGE_COMPONENT_OBJECT_GUIDE.md). `SubLedgerDbValidator`'s real levels are L1 `finsl` header, L2 parent GL + `finsl_gl`, L3 domain settings (existence-only), L4 audit `aud2_finsl` (negative path reuses "Level 4"), and it still **prints flat lines without per-level summary boxes/tables**: see [DATABASE_GUIDELINES 8.1c](../../data/DATABASE_GUIDELINES.md) and [NEW_TEST_FROM_SCRATCH_GUIDE](../../ai/NEW_TEST_FROM_SCRATCH_GUIDE.md) Step 7.

> **Status update 2026-11-26 (added by the AI-docs pass; original text left intact):** on disk and verified by file search: `TransactLedgersGridUtil`, `TdsGridUtil` (+ `TransactLedgerEntry`, `TdsRowEntry`, `TdsExceptionEntry`), `RegistrationNumbersPanel`, `BankDetailsPanel`, `ClassificationPanel`, `ItemSettingsPanel`, `PriceSettingsPanel`, `OrderSettingsPanel`, `IncomingLogisticsPanel`, `DocumentSettingsPanel`, enums `CommonButton.ADD_ROW/SELECT_SITE`, `SubLedgerSectionTitle`, `SubLedgerGridColumn`. `PaymentSettingsPanel` not found. DB column names for the extra fields in `docs/review/DOCS_MANUAL_UPDATE_GUIDE.md` are **not verified** against the schema. Current catalogue: `docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md` sections 3 and 4b.

Comprehensive master documentation for the **Sub-Ledger Common Architecture** across all five Ginesys ERP master entities:
1. **Vendor / Supplier** (`clstype = 'S'`)
2. **Customer** (`clstype = 'C'`)
3. **Sub Ledger - Other** (`clstype = 'O'`)
4. **Sub Ledger - Employee** (`clstype = 'E'`)
5. **Channel** (`clstype = 'H'`)

> [!NOTE]
> **Revision Summary:** This document has been revised based on the architectural review in [SUBLEDGER_REVIEW_AND_REVISED_PLAN.md](SUBLEDGER_REVIEW_AND_REVISED_PLAN.md). It updates the architecture from legacy Excel-only suppliers to the framework's modern **Scenario Enum + BiPredicate** design (mirroring the Finance Voucher engine: GV/AP/AR), incorporates a 4-level soft-assert Database Validation layer, defines the 10-node Extent Report structure via `StepExecutor`, establishes data claims and prerequisite backfill via `DataAvailabilityGuard`, corrects ERP database schemas, and outlines an end-to-end multi-entity execution roadmap.

> [!WARNING]
> **Planned vs existing.** Sections 3, 5.2, 6, 7 describe the *target* design. The page layer, the Vendor stack (`CreateVendor`, `MergedProcVendorDataSupplier`, `Excel/Db/ApiVendorDataSource`, `testng-vendor.xml`) and the Phase 2 Vendor classes in `fixture/master`, `validation/db/master`, `flow/master` and `reports/SubLedgerExtentDescriptionLogger` are **present on disk, uncommitted, not yet reviewed** (re-checked 2026-11-20; another process was still editing them). Only classes still marked **Planned** (Section 11) do not exist at all. None of the Phase 2 code has been run live. Corrections to the original draft are tabulated in [SUBLEDGER_REVIEW_AND_REVISED_PLAN.md](SUBLEDGER_REVIEW_AND_REVISED_PLAN.md) Section 3. A worked example of the current `CreateVendor` and the voucher reference pattern is in [MASTER_CREATE_TEST_EXAMPLE.md](../../examples/MASTER_CREATE_TEST_EXAMPLE.md). Parent docs: [MASTER_DATA_OVERVIEW.md](MASTER_DATA_OVERVIEW.md), [LEDGER_AND_SUBLEDGER.md](LEDGER_AND_SUBLEDGER.md).

---

## 1. Domain Overview & Architectural Foundation

All five sub-ledger variants originate from the primary Ginesys ERP table `finsl` and share an identical ExtJS modal dialog layout. The framework abstracts these entities into a single, cohesive architecture:

```mermaid
flowchart TD
    subgraph ScenarioLayer["Scenario Enum & BiPredicate Engine (com.gsl.utils.dataprovider.fixture.master)"]
        SLST["SubLedgerScenarioType&lt;D, P, R&gt; (Interface)<br/>loadData(refs) | execute(data, page)"]
        PF["SubLedgerPredicateFactory<br/>positiveCreateBehavior()<br/>negativeFormValidationBehavior()<br/>boundaryPassBehavior()<br/>(CONDITIONAL_TAB / INLINE_VALIDATION: Planned)"]
        FF["Domain *FixtureFactory<br/>SHOULD_RUN = BiPredicate&lt;Scenario, Method&gt;"]
        SLST --> PF
        FF --> SLST
    end

    subgraph DomainModel["Domain Model & Data Contract"]
        SLD["SubLedgerDomain (Enum)<br/>VENDOR ('S') | CUSTOMER ('C')<br/>SUB_LEDGER_OTHER ('O') | SUB_LEDGER_EMPLOYEE ('E')<br/>CHANNEL ('H')"]
        SLData["SubLedgerData (Interface Contract)<br/>getDomain(), getHeader(), getGeneral()<br/>getBilling(), getShipping(), getFinance(), getUdf()"]
    end

    subgraph CommonUI["Common Sub-Ledger UI Core (com.gsl.pages.pagecomponent.Common.subledger)"]
        SLMW["SubLedgerMasterWindow (Universal Base Window Facade)"]
        SLLPB["SubLedgerListPageBase&lt;TAdd, TList&gt; (Universal List Base)"]
        SLHP["SubLedgerHeaderPanel (ID, Name, Alias)"]
        SLFB["SubLedgerFooterBase (Save, Close)"]

        subgraph Tabs["Tab Coordinators & Sub-Panels"]
            GT["SubLedgerGeneralTab"] --> GP1["GeneralInformationPanel (information())"] & GP2["ClassPanel (generalSettings())"] & GP3["BillingPanel"] & GP4["ShippingPanel"]
            PT["SubLedgerProcurementTab"] --> PP1["DocSettings"] & PP2["ItemSettings"] & PP3["PriceSettings"] & PP4["OrderSettings"] & PP5["PaymentSettings"] & PP6["Logistics (VendorProcurementLogisticsPanel)"]
            ST["SubLedgerSalesTab"] --> SP1["DocSettings"] & SP2["AgentSettings"] & SP3["CreditSettings"] & SP4["Logistics"]
            FT["SubLedgerFinanceTab"] --> FP1["StatutorySubTab"] & FP2["LedgersSubTab"] & FP3["GeneralLedgerSubTab"] & FP4["TdsSubTab"]
            PDT["SubLedgerProductionTab"]
            UDF["SubLedgerUdfTab"]
        end
    end

    subgraph Validation["Validation & Reporting Layers"]
        DBV["SubLedgerDbValidator<br/>L1: finsl Header | L2: Child Tables<br/>L3: Settings | L4: Negative Checks"]
        EXT["Extent / StepExecutor 10-Node Tree<br/>DbGatheringExtentLogger | DescriptionLogger | ActualResultsHolder"]
    end

    subgraph ConcretePO["Concrete Domain Page Objects"]
        VA["VendorAdd"] & VLP["VendorListPage"]
        CA["CustomerAdd"] & CLP["CustomerListPage"]
        OA["SubLedgerOtherAdd"] & OLP["SubLedgerOtherListPage"]
        EA["SubLedgerEmployeeAdd"] & ELP["SubLedgerEmployeeListPage"]
        HA["ChannelAdd"] & HLP["ChannelListPage"]
    end

    SLD --> SLMW
    SLD --> SLLPB
    SLMW --> SLHP & Tabs & SLFB
    SLMW --> VA & CA & OA & EA & HA
    SLLPB --> VLP & CLP & OLP & ELP & HLP
    ScenarioLayer --> SLMW
    PF --> DBV
    PF --> EXT
```

### 1.1 Cross-Entity Configuration Matrix

| Entity | `clstype` | Ginesys Module | Window Header | ID Label | Name Label | Tabs Present |
| :--- | :---: | :--- | :--- | :--- | :--- | :--- |
| **Vendor** | `'S'` | Procurement | `Add Vendor` | `Vendor ID` | `Name` | General, Procurement, Sales, Finance, Production, UDF |
| **Customer** | `'C'` | Sales & Distribution | `Add Customer` | `Customer ID` | `Name` | General, Procurement, Sales, Finance, UDF |
| **Sub Ledger - Other** | `'O'` | Finance | `Add Sub Ledger - Other` | `Sub Ledger ID` | `Name` | General, Finance, UDF |
| **Sub Ledger - Employee** | `'E'` | Finance | `Add Sub Ledger - Employee` | `Employee ID` | `Name` | General, Finance, UDF |
| **Channel** | `'H'` | Sales & Distribution | `Add: Channel` | `Channel ID` | `Channel Name` | General, Procurement (disabled), Finance, UDF |

> [!IMPORTANT]
> The top navigation module for Sales & Distribution is spelled `MainModuleType.SALESDISTRUBTION` in the framework enum.

---

## 2. Decomposed Page Component Hierarchy

Following the granular decomposition established for the Finance Voucher engine, large tab coordinators are broken down into self-contained, single-responsibility sub-panels:

```mermaid
classDiagram
    class SubLedgerMasterWindow {
        +SubLedgerDomain domain
        +SubLedgerHeaderPanel headerPanel
        +SubLedgerGeneralTab generalTab()
        +SubLedgerProcurementTab procurementTab()
        +SubLedgerSalesTab salesTab()
        +SubLedgerFinanceTab financeTab()
        +SubLedgerProductionTab productionTab()
        +SubLedgerUdfTab udfTab()
        +clickSave()
        +clickClose()
        +verifyOnThisPage()
    }

    class SubLedgerGeneralTab {
        +information() SubLedgerGeneralInformationPanel
        +generalSettings() SubLedgerClassPanel
        +billingDetails() SubLedgerBillingDetailsPanel
        +shippingDetails() SubLedgerShippingDetailsPanel
        +selectClassName(name)
        +selectArLedger(ledger)
        +setIsMarketplace(boolean)
        +setPanDetails(avail, pan)
    }

    class SubLedgerProcurementTab {
        +documentSettings() VendorProcurementDocumentSettingsPanel
        +itemSettings() VendorProcurementItemSettingsPanel
        +priceSettings() VendorProcurementPriceSettingsPanel
        +orderSettings() VendorProcurementOrderSettingsPanel
        +paymentSettings() VendorProcurementPaymentSettingsPanel
        +logistics() VendorProcurementLogisticsPanel
        +selectPurchaseForm(form)
        +selectTaxRegion(region)
        +selectTradeGroup(group)
        +selectPurchaseTerm(term)
    }

    class SubLedgerFinanceTab {
        +statutory() SubLedgerFinanceStatutorySubTab
        +ledgers() SubLedgerFinanceLedgersSubTab
        +generalLedger() SubLedgerFinanceGeneralLedgerSubTab
        +tds() SubLedgerFinanceTdsSubTab
        +setPanDetails(avail, pan)
        +selectGstCategory(cat)
        +setGstin(gstin)
        +selectPurchaseLedger(gl)
        +setTdsApplicable(avail, source)
    }

    SubLedgerMasterWindow *-- SubLedgerGeneralTab
    SubLedgerMasterWindow *-- SubLedgerProcurementTab
    SubLedgerMasterWindow *-- SubLedgerFinanceTab
```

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

#### Production & UDF Tabs
- **`SubLedgerProductionTab`**: Jobber/production configurations.
- **`SubLedgerUdfTab`**: User Defined Fields (UDF) grid for custom metadata.

---

## 3. Scenario Enum & BiPredicate Design (Mirroring Finance Vouchers)

To align with modern framework standards established in Finance Vouchers (`VoucherScenarioType<D, P, R>`), sub-ledger testing moves away from raw Excel row loops in DB mode to a **two-tier BiPredicate architecture**:

```mermaid
flowchart LR
    subgraph LayerB["Layer B: Method Selection BiPredicate (*FixtureFactory)"]
        MR[Test Method Name e.g. 'createVendor'] --> SR["SHOULD_RUN = BiPredicate&lt;Scenario, MethodName&gt;"]
        SR --> SC["Filtered Scenarios for Method"]
    end

    subgraph LayerA["Layer A: Behavior BiPredicate (SubLedgerPredicateFactory)"]
        SC --> EX["scenario.execute(data, addPage)"]
        EX --> BF["Supplier&lt;BiPredicate&lt;Dto, AddPage&gt;&gt;"]
        BF --> POS["positiveCreateBehavior()"]
        BF --> NEG["negativeFormValidationBehavior()"]
        BF --> BND["boundaryPassBehavior()"]
        BF --> CND["CONDITIONAL_TAB_BEHAVIOR (Planned)"]
    end
```

### 3.1 Common Contract (`SubLedgerScenarioType`)
Located in package `com.gsl.utils.dataprovider.fixture.master`:
```java
public interface SubLedgerScenarioType<
        D extends SubLedgerData & InvocationData,
        P extends SubLedgerMasterWindow,
        R> {

    /** Builds scenario test data from live DB reference values and stamps scenario type onto DTO. */
    D loadData(R refs);

    /** Executes UI steps + assertions, returning true if test passed as expected. */
    boolean execute(D data, P page);
}
```

### 3.2 Domain Scenario Enums & Reusable Behaviors
Each domain implements its own enum:
* `VendorScenarioType`
* `CustomerScenarioType`
* `SubLedgerOtherScenarioType`
* `SubLedgerEmployeeScenarioType`
* `ChannelScenarioType`

Reusable behavior suppliers in `SubLedgerPredicateFactory`:
1. `positiveCreateBehavior()`: Fills form in tab order, clicks Save, handles post-save dialogs, verifies toast/list row, runs Level 1–3 DB validation via `softStep(..., Kind.DATABASE)`.
2. `negativeFormValidationBehavior()`: fills ID/Name only, clicks Save, dismisses the OK popup if one is present and logs a pass, closes the window and calls `databaseValidation`. As read, it does **not** call `finalizeAsserts` and does not assert the specific error text (present on disk, uncommitted, not yet reviewed).
3. `boundaryPassBehavior()`: currently just returns `positiveCreateBehavior()`; the max-length data comes from the scenario template (intended: Name 100 chars, ID 25 chars, PIN 6 digits, Mobile 50 chars).
4. `CONDITIONAL_TAB_BEHAVIOR` (**Planned**, no such method yet): Tests dynamic UI interactions (e.g., TDS Enabled &rarr; TDS Source required; GST Category Registered &rarr; GSTIN required; Is Marketplace Yes &rarr; Channel Code required; Shipping Copy Billing checkbox).
5. `INLINE_VALIDATION_BEHAVIOR` (**Planned**, no such method yet; `INLINE_EMAIL_FORMAT` has no dedicated behaviour): Asserts field-level client validations without attempting to save.

### 3.3 Initial Scenario Catalogue
- **Universal / Common:** `POSITIVE_MANDATORY_ONLY`, `POSITIVE_FULL_PROCUREMENT`, `POSITIVE_WITH_TDS_194Q`, `POSITIVE_GST_REGISTERED`, `POSITIVE_GST_UNREGISTERED`, `POSITIVE_SHIPPING_COPY_BILLING`, `NEG_BLANK_ID`, `NEG_BLANK_NAME`, `NEG_BLANK_CLASS`, `NEG_BLANK_AR_AP_LEDGER`, `NEG_DUPLICATE_ID`, `NEG_INVALID_PAN`, `NEG_INVALID_GSTIN`, `NEG_TDS_NO_SOURCE`, `BOUND_MAX_LEN_NAME`, `BOUND_MAX_LEN_ID`, `INLINE_EMAIL_FORMAT`.
- **Channel Specific:** `CH_POSITIVE_MARKETPLACE`, `CH_NEG_MARKETPLACE_NO_CODE`.
- **Customer Specific:** `CU_POSITIVE_CREDIT_LIMIT`, `CU_NEG_EXCEEDED_CREDIT`.
- **Sub Ledger Other / Employee:** Limited to General and Finance tabs.

### 3.4 Checklist: Adding a New Sub-Ledger Scenario
1. Add constant to domain enum `*ScenarioType` with appropriate prefix (`POSITIVE_`, `NEG_`, `BOUND_`, `INLINE_`).
2. Add template loader method `xxxTemplate(Refs)` stamping test-case ID.
3. Reuse behavior from `SubLedgerPredicateFactory` (or add new `Supplier<BiPredicate<Dto, Add>>` if UI interaction differs).
4. Add case to `SHOULD_RUN` in domain `*FixtureFactory` (explicitly list every test method).
5. Add row to `CoverageCatalog` (tier MANDATORY vs REGRESSION) and `SubLedgerExecutionGroup`.
6. Extend `SubLedgerLiveDbRefs` and Data Source loader if new live DB references are required.
7. Add test method to test class if needed, and update suite XML.

---

## 4. Contract Cleanup & Per-Domain DTOs

### 4.1 Decoupled `SubLedgerData` Interface
`SubLedgerData` (`com.gsl.testdata.dto.SubLedgerData`, untracked) is now **clean** (Phase 1 done): 17 common getters (`getDomain()`, `getMasterTestData()`, `getDbGatheringLog()`, `getSubLedgerId()`, `getSubLedgerName()`, `getAlias()`, `getClassName()`, `getArApLedger()`, `getContactPerson()`, `getMobileNo()`, `getAddress()`, `getCity()`, `getPincode()`, `getPanNo()`, `getGstCategory()`, `getGstinNo()`, `isTdsApplicable()`) and no `Vendor*` import (re-checked 2026-11-20; the file was recently edited, so re-verify before relying on the list). Vendor-specific members such as `getExistingVendorId()` stay in `MergedProcurementVendorData`. The earlier draft's getter names (`getClassCode()`, `getArApLedgerCode()`, `getGstStateCode()`) are not the code's names.

### 4.2 Per-Domain DTO Implementation
- [`MergedProcurementVendorData`](../../../src/main/java/com/gsl/testdata/dto/MergedProcurementVendorData.java) (Exists, implements `SubLedgerData`).
- `MergedCustomerData` (New, adds Customer credit rating, credit limit, due days).
- `MergedSubLedgerOtherData` (New, General + Finance statutory fields).
- `MergedSubLedgerEmployeeData` (New, General + Finance statutory fields).
- `MergedChannelData` (New, adds `isMarketplace`, `recalculateTax`, `allowAutoGstDocNumber`, `marketplaceChannelCode`).

---

## 5. Tri-Source Test Data Engine & Data Claims

Data sourcing is strictly separated from test execution run modes:

```mermaid
flowchart TD
    DS[TestNG @DataSupplier] --> SWITCH{testdata.source}

    SWITCH -->|DB| D1[VendorFixtureFactory.scenariosFor(method)]
    D1 --> D2[Emit DTO Placeholders with ScenarioType]
    D2 --> D3[SubLedgerLazyLoader.forVendorScenario -> DbVendorDataSource.loadFreshForScenario]
    D3 --> D4[SubLedgerLiveDbRefs from plain DB lookups -> scenarioType.loadData(refs)]
    D4 -->|Target, Planned| D5[DataAvailabilityGuard.selectOrBackfill + DataClaims, SkipException on shortage]

    SWITCH -->|EXCEL| E1[Read Vendor.xlsx via ZeroCell]
    E1 --> E2[ExcelVendorDataSource calls SubLedgerIdGenerator.resolveId for DYNAMIC IDs]

    SWITCH -->|API| A1[Today: literal DTO built in ApiVendorDataSource]
    A1 --> A2[Target: PartyMasterWebApiClient / PartyRequestFactory / VendorMasterCreateRequest - Planned]
```

### 5.1 Real Database Schema & Prerequisites (verified on clone-staging, 2026-11-20)
* **Account Class:** `admcls` (`clstype IN ('S','C','O','E','H') AND ext = 'N'`). `clstype` lives on `admcls`, not on `finsl`; join `finsl.clscode`. Values present: A,C,D,E,H,J,O,S,T. `DbVendorDataSource.fetchLiveDbRefs()` filters only `clstype = 'S'`.
* **AR/AP Ledgers:** `fingl` (`DbVendorDataSource` uses `costapp = 'N' AND srctype IN ('S','G')`; no `ext` filter in code today).
* **Tax Region:** `admcmptax`. **Trade Group:** `fintradegrp`. **Purchase Terms:** `purtermmain`. The original draft's `invtaxregion`, `invtradegrp`, `findocterm`, `fintdssec` do **not** exist. `ext = 'N'` filters are a Planned improvement; the current code has none.
* **TDS:** `fintdstype`, exceptions in `fintds_exception`; `finsl.tds_app` + `tdssrccode`.
* **Cities / States:** `admcity` (used by `DbVendorDataSource`); `admstate` TODO(verify).
* **`finsl` child tables that exist:** `finsl_gl` (code, slcode, glcode, ext), `finsl_gl_site` (code, finsl_gl_code, admsite_code, ext), `finsl_ou` (slcode, admou_code, termcode, fintradegrp_code, purtermmain_code, admsite_code, pricelistcode, purformcode, saltradegrp_code, salformcode, ...), `finsl_ou_site`, `finsl_loccode`, `finsl_back`, `finslop`; audit tables `aud2_finsl`, `aud2_finsl_ou`, `aud2_finsl_ou_site`, `aud2_finslop`.
* **Tables that do NOT exist:** `finsl_gstin`, `finsl_tds`.
* **GSTIN is on `finsl`:** `cp_gstin_no`, `cp_gstin_date`, `cp_gstin_state_code`, `cp_category_code`. Other columns: extinct flag `ext`; alias = `abbre`; company type `companytype`; industry type `industrytype`; contact person `bcp`; `pan`.
* **Channel columns:** `is_marketplace`, `ecomchnlcode` (marketplace channel code), `appl_inv_num_for_gst`, `recalculate_tax`. **Customer credit:** `crdays`, `cramt`, `crtolerance`, `croverduedays`, `croverdueamt`. **Bank:** `bankname`, `bankaccountno`, `bankmicrcode`, `bankifccode`, `bankrtgscode`, `chqlabel`. **Settings:** `admcmptax_code`, `fintradegrp_code`, `purtermmain_code`, `admcurrency_code`, `purformcode`, `saltradegrp_code`, `salformcode`, `purchase_glcode`, `purchase_return_glcode`.

### 5.2 Unique ID Generation & Claims
- **DB mode (present on disk, uncommitted, not yet reviewed):** `VendorTemplateLoader` takes the `slid` from `SubLedgerIdGenerator.generateVendorId()` = `{PREFIX}_{yyMMddHHmmss}_{RAND4}`, e.g. `VN_261119235800_8421` (prefixes VN/CU/SO/SE/CH). The `DB_VND_*` strings (`DB_VND_MANDATORY`, `DB_VND_FULL`, ...) are **test-case ids only**, not vendor ids. No claim is taken.
- **API mode:** `ApiVendorDataSource` still builds `API_VND_<suffix>` (`suffix = System.currentTimeMillis() % 100000`) and does not call the API. `UniqueNameGenerator` (`com.gsl.api.core`) is an API helper (items/batches) and does **not** resolve `DYNAMIC`.
- **Excel mode:** `SubLedgerIdGenerator.resolveId(id, domain)` turns null/blank/`DYNAMIC` into a generated id, and `ExcelVendorDataSource` calls it (lines ~90 and ~148 as of 2026-11-20).
- **Planned:** a `DataClaims` claim under namespace `SL`, and `DataAvailabilityGuard`/backfill for prerequisite masters. None of `DataClaims`, `DataAvailabilityGuard` or backfill is used by the Vendor sources yet.

---

## 6. Comprehensive 4-Level Database Validation Layer

`SubLedgerDbValidator` and `SubLedgerDbContext` (package `com.gsl.validation.db.master`) are **present on disk, uncommitted, not yet reviewed**; `CreateVendor` reaches them through `SubLedgerPredicateFactory`. They replace the old 54-line existence check (`VendorDbValidator`), which still exists but is no longer called by `CreateVendor`. The levels below are the target design; the review doc (Section 3.2) lists gaps found in the code (Level 2/3 only log).

```mermaid
flowchart TD
    subgraph Orchestrator["SubLedgerDbValidator.validate(SubLedgerDbContext)"]
        L1["Level 1: FinSlValidator (Header)<br/>slid, slname, abbre (alias), clscode, glcode, cmpcode<br/>clstype (via admcls), ext='N', pan, cp_category_code, cp_gstin_*, tds_app<br/>address/city/pin/phone/email, bank fields, channel flags"]
        L2["Level 2: Child Tables<br/>finsl_gl (Transact/Purchase GL)<br/>finsl_gl_site (Applicable Sites)<br/>fintds_exception (TDS exceptions via FinTdsExceptionDao)<br/>finsl_ou (OU mapping / settings)"]
        L3["Level 3: Settings Verification<br/>Procurement & Sales settings conditional on domain"]
        L4["Level 4: Negative Scenario Checks<br/>Assert NO finsl row for NEG_*<br/>Assert count=1 for duplicate ID"]
        
        L1 --> L2 --> L3 --> L4
    end

    subgraph Reporting["Reporting & Diagnostics"]
        ARH["ActualResultsHolder / ActualResultsLogger<br/>Column | Expected | Actual | Status"]
        DBL["DatabaseLogger (validationStart / checkPassed / checkFailed)"]
        RL["ReportLogger.db('── Level N ──')"]
    end

    Orchestrator --> Reporting
```

### 6.1 Validation Levels
1. **Level 1 (`FinSlValidator`):**
   * Verifies primary record in `finsl`: `slid`, `slname`, `abbre` (alias), `clscode` matching selected Class, `glcode` matching parent AR/AP ledger, `cmpcode`, `clstype` (from `admcls` via `clscode`) matching the domain's class type, `ext = 'N'`, `pan`, `cp_category_code`, `tds_app`, contact person, mobile, address, city, state, pin, bank fields (Bank Name, Account No, MICR, IFSC, RTGS, Cheque Label), Channel flags (`isMarketplace`, `recalcTax`, `autoGstDoc`, channel code), and Customer credit limits.
2. **Level 2 (Child Tables):**
   * `finsl_gl`: Default Purchase & Purchase Return ledgers, transact ledgers.
   * `finsl_gl_site`: Applicable site mappings.
   * GSTIN: columns on `finsl` itself (`cp_gstin_no`, `cp_gstin_date`, `cp_gstin_state_code`, `cp_category_code`). There is no `finsl_gstin` table (verified on clone-staging).
   * `fintds_exception`: TDS exceptions (using `FinTdsExceptionDao`); `finsl.tds_app` + `tdssrccode` on the header. There is no `finsl_tds` table.
   * `finsl_ou`: per-OU settings and mapping (term, trade group, price list, forms).
   * *Rule:* add asserts only for tables/columns confirmed on the live DB. Column lists of `finsl_ou`/`finsl_gl`/`finsl_gl_site` beyond those named in Section 5.1 are TODO(verify).
   * *Validation SQL:* the original draft's SQL on `finsl_ou`/`finsl_gstin`/`finsl_tds` with columns `alias, cptype, indtype, pan, cpcategorycode` is superseded; use `abbre`, `companytype`, `industrytype`, `pan`, `cp_category_code`. The legacy `VendorDbValidator` selects only `slcode, slid, slname, glcode, clscode, cmpcode, tds_app`.
3. **Level 3 (Settings Verification):**
   * Domain-conditional checks based on the tab presence matrix (e.g. Procurement settings verified only for Vendor; Sales settings verified only for Customer).
4. **Level 4 (Negative Checks):**
   * Validates that for negative scenarios (`NEG_*`), **no row** was created in `finsl`.
   * For duplicate ID attempts, asserts that `countBySlid` equals exactly 1.

### 6.2 Flow & Gating Integration
- `SubLedgerDbContext` (`@Builder`; `SubLedgerPredicateFactory` sets `domain`, `slid`, `testData`, `saveStartTime`; present on disk, uncommitted, not yet reviewed).
- Executed via `SubLedgerSaveFlowSteps.databaseValidation(ctx, slid -> new SubLedgerDbValidator().validate(...))`, which wraps `softStep(ctx, "Database Validation", Kind.DATABASE, ...)`.
- Gated by `ValidationSwitches.run(Area.DB)` (`validation.db.enabled`, `report.validation.db.enabled`, `db.available`).
- When `db.available=no` (e.g. QA Prod): falls back (Planned) to `SubLedgerApiStateChecks` via WebAPI (`PartyMasterWebApiClient`); `validation.nodb.mode=API|SKIP`.

---

## 7. Extent Report Structure using `StepExecutor`

`CreateVendor` now wraps Login, `Open Procurement → Vendor List` and `Open Add Form` in `StepExecutor.step`, logs `DbGatheringExtentLogger` + `SubLedgerExtentDescriptionLogger`, then calls `scenarioType.execute`, whose behaviour (`SubLedgerPredicateFactory` / `SubLedgerSaveFlowSteps`) adds the fill/save/validation steps (present on disk, uncommitted, not run live). The **target** is the 10-node tree used by General Voucher (`CreateGeneralVoucher`, `VoucherSaveFlowSteps`); compare the real report to it after the first live run:

```mermaid
flowchart TD
    N1["1. Root Node: [<TestCaseId>-NN] <sentence> [i/n]"]
    N2["2. Login to Application"]
    N3["3. Test Data Gathering 📋 Resolution + 🔍 SQL Queries"]
    N4["4. Header Table + Expected Results (SubLedgerExtentDescriptionLogger)"]
    N5["5. Open <Module> → <Entity> List & Open Add Form"]
    N6["6. Capture blank-form UI state (required; see UI validation plan)"]
    N7["7. Scenario Steps in Tab Order (StepExecutor.step + StepSummaryBuffer)<br/>• Fill Header<br/>• Fill General Tab (Groups: Info / Class / Billing / Shipping)<br/>• Fill Procurement Tab (Groups: Doc / Item / Price / Order / Logistics)<br/>• Fill Sales Tab<br/>• Fill Finance Tab (Groups: Statutory / Ledgers / GL / TDS)<br/>• Fill Production / UDF Tabs"]
    N8["8. Click Save, Handle Post-Save Dialogs, Verify Save Result, Close Modal"]
    N9["9. Validation Steps (softStep)<br/>• Database Validation (Level 1–4)<br/>• or API Validation (if db.available=no)<br/>• Finalize Save Assertions (CombinedValidationError)"]
    N10["10. Listener Tail: Test Result, Actual Results Tables, RCA Banner, Logs & Snapshot"]

    N1 --> N2 --> N3 --> N4 --> N5 --> N6 --> N7 --> N8 --> N9 --> N10
```

### 7.1 Key Reporting Implementation Items
- **Soft Step Mechanics** (voucher originals: `VoucherSaveFlowSteps.softStep/finalizeAsserts`, `CombinedValidationError.Kind {UI, DATABASE, SNAPSHOT, OTHER}`, `StepExecutor.stepSoft`). **Known gap:** `SubLedgerSaveFlowSteps` (with `SubLedgerSaveCtx`) duplicates `softStep`/`finalizeAsserts` from `VoucherSaveFlowSteps` instead of sharing them, against [no-duplication](../../conventions/no-duplication.md); the fix is a shared domain-agnostic soft-step helper (`FlowStepSupport` / `SaveFlowContext`) used by both.
- **Title Sentence Builder** (**Planned**, class does not exist; `FinanceDomainReporter.supports()` matches only the voucher DTOs today): `SubLedgerDescriptionBuilder` generating descriptive titles:
  * e.g. `"Create Vendor <name> with TDS 194Q, GST registered"`.
- **Expected Results:** `SubLedgerExtentDescriptionLogger` (`com.gsl.reports`; present on disk, uncommitted, not yet reviewed; called from `CreateVendor`) produces structured expected tables; sharing them with the coverage spreadsheet is Planned.
- **Actual Results:** `SubLedgerActualResultsLogger` (**Planned**, not on disk) rendering side-by-side DB comparison tables (Column / Expected / Actual / Status).

### 7.2 UI Validation (Planned)
UI validation is a required part of every master create test, not an optional node 6. It needs `SubLedgerUiSpec` (one per domain), `SubLedgerUiValidationStage`, a generalised `UiStyleScope` (`set(SubLedgerDomain)` selects the `SubLedger` sheet), and `SubLedger` rows in `Finance/UiStyleBaseline.xlsx` (new columns `Visible`, `Options`, `Placeholder`, `Tooltip`, `TabOrder`). It reuses `UiComponentValidator`, `UiValidationReporter` and `UiStyleBaseline` (one stage per kind, no parallel validator). Flow position: `Capture blank-form UI state` after `Open Add Form`, per-tab capture around each tab fill, soft `UI Validation` before `Click Save`, flushed by `finalizeAsserts`. Channel's Procurement tab is disabled by design and is asserted, not skipped. Full design, tab matrix and phasing: [SUBLEDGER_UI_VALIDATION_PLAN.md](SUBLEDGER_UI_VALIDATION_PLAN.md). No master-form UI validation code exists; master DOM, labels and window titles are `TODO(verify)`.

---

## 8. Downstream Transaction Readiness Matrix

| Field Name | Tab Location | Mandatory for Master? | Required for Purchase Invoice (PI)? | Required for Service Invoice (SI)? | Required for Sales Service Invoice (SSI)? | Consequence if Omitted |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| **Vendor ID / Name** | Header | **Yes** | **Yes** | **Yes** | **Yes** | Cannot identify party |
| **Class Name** | General &rarr; Class | **Yes** | **Yes** | **Yes** | **Yes** | Determines master type (`S`, `C`, etc.) |
| **AR/AP Ledger** | General &rarr; Class | **Yes** | **Yes** | **Yes** | **Yes** | Journal vouchers cannot credit/debit party |
| **Contact / Mobile** | General &rarr; Billing | **Yes** | No | No | No | Communication alerts fail |
| **Billing City / State / Pin** | General &rarr; Billing | Conditional | **Yes** | **Yes** | **Yes** | GST Place of Supply (POS) calculation fails |
| **Tax Region** | Procurement &rarr; Doc | No | **Yes** | No | No | Interstate vs Intrastate tax rule undetermined |
| **Trade Group** | Procurement &rarr; Doc | No | **Yes** | No | No | GST rate calculation engine fails |
| **Purchase Term** | Procurement &rarr; Doc | No | **Yes** | No | No | Due date & cash discount cannot be calculated |
| **Purchase Ledger** | Finance &rarr; Ledgers | No | **Yes** | No | No | Cannot auto-post inventory purchase ledger |
| **PAN No** | Finance &rarr; Statutory | Conditional | **Yes** | **Yes** | No | Higher withholding tax rate (Section 206AA) triggered |
| **GSTIN & GST State** | Finance &rarr; Statutory | Conditional | **Yes** | **Yes** | No | Input Tax Credit (ITC) disallowed; GSTR-2B mismatch |
| **TDS Applicable & Source** | Finance &rarr; TDS | No | **Yes** (if &gt;₹50L) | **Yes** (194C/J) | No | Non-deduction penalties under Income Tax Act |
| **Sales Trade Group / Term** | Sales &rarr; Doc | No | No | No | **Yes** | Outward service tax calculation fails |
| **Credit Limit / Days** | Sales &rarr; Credit | No | No | No | **Yes** | Invoicing blocked if overdue checks enabled |

---

## 9. Navigation, Suites & Profiles

### 9.1 Sales & Distribution Navigation
Both pieces exist (verified 2026-11-20); the Vendor equivalent is `NavigationUtils.navigateToProcurementSetupSideMenu(homePage, SetupMenuType.VENDOR, VendorListPage.class)`:
* `com.gsl.pages.enums.SalesDistribution.Setup.SetupMenuType` with `CUSTOMER("Customer", "Customer", "Customers")` and `CHANNEL("Channel", "Channel", "Channels")`.
* `NavigationUtils.navigateToSalesDistributionSetupSideMenu(homePage, menuType, targetListPageClass)` (~line 334). No Customer/Channel test has exercised it yet.

### 9.2 Test Suites & Maven Profiles
* Existing: `testng-vendor.xml` (repo root) and pom profile `vendor-create` (`pom.xml`), which is **not yet** listed in `Jenkinsfile allowedProfiles()` nor `docs/jenkins-profiles.md`.
* Planned suites: `testng-customer.xml`, `testng-subledger-other.xml`, `testng-subledger-employee.xml`, `testng-channel.xml`.
* Umbrella Suite: `testng-subledger-mandatory.xml`.
* Maven profiles in `pom.xml` (only `vendor-create` exists today):
  * `vendor-create` (exists)
  * `customer-create`
  * `subledger-other-create`
  * `subledger-employee-create`
  * `channel-create`
  * `subledger-mandatory`
* Registered in `Jenkinsfile allowedProfiles()` and `docs/jenkins-profiles.md`.

### 9.3 Existing lifecycle API and dry run
- Today's calls in `CreateVendor`: `SessionManager.ensureLoggedIn(UserCredential)`, `listPage.clickAdd()`, `testData.getScenarioType().execute(testData, addPage)`, `SetupMenuType.VENDOR` (enum, not a string); `VendorSaveFlowSteps.fillAndSaveVendor` is the legacy path and is no longer called by the test. The earlier draft's `clickAddButton`, `executeSaveFlow`, `navigateToProcurementSetupSideMenu("Vendor")` and `ensureLoggedIn(Credentials)` are not the code's names. `searchById`, `verifyRowPresent` and `verifyOnThisPage` on `VendorListPage` are unverified (it is a thin subclass of `SubLedgerListPageBase`).
- Dry run: `-Dfw.selection.dryRun=true` only reports the selection (`TestExecutionConfigFactory`, `AnnotationMethodInterceptor`); it does not run a health check, a DB connectivity check or any browser step.

---

## 10. Implementation Phasing & Roadmap

```mermaid
flowchart TD
    P1["Phase 1: Contract Decoupling & Doc Fixes<br/>• Clean SubLedgerData interface (done)<br/>• Archive legacy Vendor*Tab duplicates"]
    P2["Phase 2: Vendor Implementation on Scenario Enum<br/>• VendorScenarioType & SubLedgerPredicateFactory (on disk, unreviewed)<br/>• SubLedgerDbValidator (on disk, unreviewed)<br/>• StepExecutor 10-node Extent report tree<br/>• Validate via dry-run & live clone-staging (pending)"]
    P3["Phase 3: Finance Sub-Ledgers<br/>• SubLedgerOtherAdd / SubLedgerEmployeeAdd<br/>• SubLedgerOtherScenarioType / EmployeeScenarioType<br/>• MergedSubLedgerOtherData / EmployeeData"]
    P4["Phase 4: S&D Sub-Ledgers<br/>• CustomerAdd & ChannelAdd integration<br/>• CustomerScenarioType & ChannelScenarioType<br/>• MergedCustomerData & MergedChannelData"]
    P5["Phase 5: CI/CD & Suite Integration<br/>• TestNG suites & Pom profiles<br/>• Jenkinsfile & Profile docs registration<br/>• API mode parity validation"]

    P1 --> P2 --> P3 --> P4 --> P5
```

---

## 11. Source Code Inventory & Reference Map

| Component / File | Purpose | Package / Location | Status |
| :--- | :--- | :--- | :--- |
| [`SubLedgerDomain`](../../../src/main/java/com/gsl/enums/SubLedgerDomain.java) | Domain enum for all 5 sub-ledger types | `com.gsl.enums` | **Active** |
| [`SubLedgerData`](../../../src/main/java/com/gsl/testdata/dto/SubLedgerData.java) | Decoupled common DTO interface contract | `com.gsl.testdata.dto` | **Clean** (17 getters, no `Vendor*` import; untracked, on disk) |
| [`SubLedgerMasterWindow`](../../../src/main/java/com/gsl/pages/pagecomponent/Common/subledger/SubLedgerMasterWindow.java) | Universal modal window base facade | `com.gsl.pages.pagecomponent.Common.subledger` | **Active** |
| [`SubLedgerListPageBase`](../../../src/main/java/com/gsl/pages/pagecomponent/Common/subledger/SubLedgerListPageBase.java) | Universal list page base | `com.gsl.pages.pagecomponent.Common.subledger` | **Active** |
| [`SubLedgerHeaderPanel`](../../../src/main/java/com/gsl/pages/pagecomponent/Common/subledger/SubLedgerHeaderPanel.java) | Dynamic ID, Name, Alias locator binding | `com.gsl.pages.pagecomponent.Common.subledger` | **Active** |
| [`SubLedgerFooterBase`](../../../src/main/java/com/gsl/pages/pagecomponent/Common/subledger/SubLedgerFooterBase.java) | Save, Close buttons & window container | `com.gsl.pages.pagecomponent.Common.subledger` | **Active** |
| [`SubLedgerGeneralTab`](../../../src/main/java/com/gsl/pages/pagecomponent/Common/subledger/SubLedgerGeneralTab.java) | General Tab coordinator & sub-panels | `com.gsl.pages.pagecomponent.Common.subledger` | **Active** |
| [`SubLedgerFinanceTab`](../../../src/main/java/com/gsl/pages/pagecomponent/Common/subledger/SubLedgerFinanceTab.java) | Finance Tab coordinator & sub-panels | `com.gsl.pages.pagecomponent.Common.subledger` | **Active** |
| [`SubLedgerProcurementTab`](../../../src/main/java/com/gsl/pages/pagecomponent/Common/subledger/SubLedgerProcurementTab.java) | Procurement Tab coordinator | `com.gsl.pages.pagecomponent.Common.subledger` | **Active** |
| [`SubLedgerSalesTab`](../../../src/main/java/com/gsl/pages/pagecomponent/Common/subledger/SubLedgerSalesTab.java) | Sales Tab coordinator | `com.gsl.pages.pagecomponent.Common.subledger` | **Active** |
| [`VendorAdd`](../../../src/main/java/com/gsl/pages/Procurement/Setup/VendorAdd.java) | Vendor Add modal window | `com.gsl.pages.Procurement.Setup` | **Active** |
| [`VendorListPage`](../../../src/main/java/com/gsl/pages/Procurement/Setup/VendorListPage.java) | Vendor List page | `com.gsl.pages.Procurement.Setup` | **Active** |
| [`CustomerAdd`](../../../src/main/java/com/gsl/pages/SalesDistribution/Setup/CustomerAdd.java) | Customer Add modal window | `com.gsl.pages.SalesDistribution.Setup` | **Active** |
| [`CustomerListPage`](../../../src/main/java/com/gsl/pages/SalesDistribution/Setup/CustomerListPage.java) | Customer List page | `com.gsl.pages.SalesDistribution.Setup` | **Active** |
| [`SubLedgerOtherAdd`](../../../src/main/java/com/gsl/pages/Finance/Setup/SubLedgerOtherAdd.java) | Sub Ledger - Other modal window | `com.gsl.pages.Finance.Setup` | **Active** |
| [`SubLedgerOtherListPage`](../../../src/main/java/com/gsl/pages/Finance/Setup/SubLedgerOtherListPage.java) | Sub Ledger - Other List page | `com.gsl.pages.Finance.Setup` | **Active** |
| [`SubLedgerEmployeeAdd`](../../../src/main/java/com/gsl/pages/Finance/Setup/SubLedgerEmployeeAdd.java) | Sub Ledger - Employee modal window | `com.gsl.pages.Finance.Setup` | **Active** |
| [`SubLedgerEmployeeListPage`](../../../src/main/java/com/gsl/pages/Finance/Setup/SubLedgerEmployeeListPage.java) | Sub Ledger - Employee List page | `com.gsl.pages.Finance.Setup` | **Active** |
| [`ChannelAdd`](../../../src/main/java/com/gsl/pages/SalesDistribution/Setup/ChannelAdd.java) | Channel Add modal window | `com.gsl.pages.SalesDistribution.Setup` | **Active** |
| [`ChannelListPage`](../../../src/main/java/com/gsl/pages/SalesDistribution/Setup/ChannelListPage.java) | Channel List page | `com.gsl.pages.SalesDistribution.Setup` | **Active** |
| [`CreateVendor`](../../../src/test/java/com/tests/Procurement/Setup/CreateVendor.java) | Vendor create test | `com.tests.Procurement.Setup` | **Active** |
| `VendorSaveFlowSteps` | Legacy `fillAndSaveVendor` StepExecutor blocks; no longer called by `CreateVendor` | `com.gsl.flow.Procurement` | Legacy (on disk) |
| `VendorDbValidator` | 54-line `finsl` existence check; no longer called by `CreateVendor` | `com.gsl.validation.db.procurement` | Legacy (on disk) |
| `MergedProcVendorDataSupplier` | Source router (EXCEL/DB/API; falls back to Excel on non-skip failure) | `com.gsl.utils.dataprovider` | **Active** |
| `ExcelVendorDataSource` / `DbVendorDataSource` / `ApiVendorDataSource` | Vendor data sources | `com.gsl.utils.dataprovider.source.procurement` | **Active** |
| `MergedProcurementVendorData`, `VendorFieldLabel`, `VendorTab` | Vendor DTO and label/tab enums | `com.gsl.testdata.dto`, `com.gsl.pages.enums.Procurement.Setup` | **Active** |
| `testng-vendor.xml` / profile `vendor-create` | Suite and Maven profile | repo root / `pom.xml` | **Active** (Jenkins/docs registration missing) |
| `SubLedgerScenarioType` | Common ScenarioType interface | `com.gsl.utils.dataprovider.fixture.master` | **On disk, uncommitted, unreviewed** |
| `VendorScenarioType` | Vendor ScenarioType enum | `com.gsl.utils.dataprovider.fixture.master` | **On disk, uncommitted, unreviewed** |
| `SubLedgerPredicateFactory` | Reusable behaviours `positiveCreateBehavior()`, `negativeFormValidationBehavior()`, `boundaryPassBehavior()` | `com.gsl.utils.dataprovider.fixture.master` | **On disk, uncommitted, unreviewed** |
| `VendorFixtureFactory` | Scenario generator, `placeholder()`, `SHOULD_RUN` (`default -> false`) | `com.gsl.utils.dataprovider.fixture.master` | **On disk, uncommitted, unreviewed** |
| `VendorTemplateLoader` | Per-scenario Vendor DTO templates (test-case ids `DB_VND_*`) | `com.gsl.utils.dataprovider.fixture.master` | **On disk, uncommitted, unreviewed** |
| `SubLedgerLiveDbRefs` | Live DB reference values (builder) | `com.gsl.utils.dataprovider.fixture.master` | **On disk, uncommitted, unreviewed** |
| `SubLedgerIdGenerator` | `generateId/generateVendorId/resolveId`; ids `VN_<yyMMddHHmmss>_<rand4>` | `com.gsl.utils.dataprovider.fixture.master` | **On disk, uncommitted, unreviewed** (called by `VendorTemplateLoader`, `ExcelVendorDataSource`) |
| `SubLedgerLazyLoader` | Resolves a placeholder DTO into full data (`forVendorScenario`) | `com.gsl.utils.dataprovider.fixture.master` | **On disk, uncommitted, unreviewed** |
| `SubLedgerDbValidator` | Leveled soft-assert DB validator | `com.gsl.validation.db.master` | **On disk, uncommitted, unreviewed** (Level 2/3 only log, see review doc 3.2) |
| `SubLedgerDbContext` | Validation context with `saveStartTime` | `com.gsl.validation.db.master` | **On disk, uncommitted, unreviewed** |
| `SubLedgerSaveFlowSteps` / `SubLedgerSaveCtx` | Common step-executed save flow and context | `com.gsl.flow.master` | **On disk, uncommitted, unreviewed** (duplicates `softStep`/`finalizeAsserts` from `VoucherSaveFlowSteps`) |
| `SubLedgerExtentDescriptionLogger` | Structured Expected Results logging | `com.gsl.reports` | **On disk, uncommitted, unreviewed** (called by `CreateVendor`) |
| `SubLedgerActualResultsLogger` | Actual Results tables | `com.gsl.reports` | **Planned** (not on disk) |
| `SubLedgerDescriptionBuilder` | Title sentence builder | `com.gsl.reports` (proposed) | **Planned** (not on disk) |
| `SubLedgerApiStateChecks` | API read-back when `db.available=no` | `com.gsl.validation.api` (proposed) | **Planned** (not on disk) |
| `SubLedgerExecutionGroup` | MANDATORY/REGRESSION tiers; Vendor has no `CoverageCatalog` row yet | `com.gsl.utils.dataprovider.fixture.master` (proposed) | **Planned** (not on disk) |
| `CustomerScenarioType`, `SubLedgerOtherScenarioType`, `SubLedgerEmployeeScenarioType`, `ChannelScenarioType` | Per-domain scenario enums | `com.gsl.utils.dataprovider.fixture.master` | **Planned** (Phase 3/4, not on disk) |
| `MergedCustomerData` | Customer DTO | `com.gsl.testdata.dto` | **Planned** (Phase 4) |
| `MergedSubLedgerOtherData` | Sub Ledger Other DTO | `com.gsl.testdata.dto` | **Planned** (Phase 3) |
| `MergedSubLedgerEmployeeData` | Sub Ledger Employee DTO | `com.gsl.testdata.dto` | **Planned** (Phase 3) |
| `MergedChannelData` | Channel DTO | `com.gsl.testdata.dto` | **Planned** (Phase 4) |

---

## Source of Truth
`SUBLEDGER_REVIEW_AND_REVISED_PLAN.md`; `CreateVendor`, `SubLedgerPredicateFactory`, `VendorFixtureFactory`, `SubLedgerIdGenerator`, `MergedProcVendorDataSupplier`, `*VendorDataSource`, `SubLedgerData`, `ArVoucherScenarioType`, `GeneralVoucherDbValidator`, `StepExecutor`; DB facts verified on clone-staging (`clone-idealdb`, read-only probe 2026-11-20).

## Status
Partially Verified. Class existence re-checked on disk 2026-11-20; the Phase 2 Vendor classes are present uncommitted and not yet reviewed or run live; the remaining classes in Section 11 marked Planned do not exist.

## Last Reviewed
2026-11-20

## Known Gaps
- Column lists of `finsl_ou`, `finsl_gl`, `finsl_gl_site` beyond Section 5.1 are TODO(verify); `admstate` and UI strings (`Add: Channel`) are unverified.
- Phase 2 classes are being edited by another process; re-verify before relying on any signature.
- `SubLedgerSaveFlowSteps` duplicates `softStep`/`finalizeAsserts`; Vendor has no `CoverageCatalog` row and no `SubLedgerExecutionGroup` yet; `negativeFormValidationBehavior()` does not call `finalizeAsserts`.
- `vendor-create` is missing from `Jenkinsfile allowedProfiles()` and `docs/jenkins-profiles.md`.
- Sales & Distribution navigation exists but is unexercised by any Customer/Channel test.
- UI validation for the five master forms is not implemented (Section 7.2; [SUBLEDGER_UI_VALIDATION_PLAN.md](SUBLEDGER_UI_VALIDATION_PLAN.md)); master locators, tab disabled class and window titles are unverified against the live UI.
