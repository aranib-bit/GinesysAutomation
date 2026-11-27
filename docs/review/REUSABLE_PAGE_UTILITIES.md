# Reusable Web-Page & Test Utilities (Master & Sub-Ledger Architecture)

## Purpose
This document catalogs the shared web-page components, field controllers, test harnesses, and data-resolution utilities built to eliminate duplication across Ginesys ERP master screens (`Vendor`, `Customer`, `Channel`, `Sub Ledger - Others`, `Sub Ledger - Employees`, and `Ledger`).

---

## 1. Reusable UI Page Components & Controls

### 1.1 `SelectApplicableSitePopup`
- **Class:** `com.gsl.pages.pagecomponent.Common.SelectApplicableSitePopup`
- **Pattern:** Handles the ExtJS `"Select Applicable Site"` / `"Select Site"` modal popup (`Search...` filter, grid row-checker selection with `x-grid-item-selected` verification, and `Populate`/`OK` confirmation).
- **Consumers:**
  - `TransactLedgersGridUtil` (Sub-Ledger `Finance -> General Ledger -> Applicable Sites`)
  - `LedgerAdd` (Finance `Ledger -> Applicable Sites -> Select Site`)
- **Rule:** Native Selenium clicks + visible wait only; no ExtJS store/model injection.

### 1.2 `ExtTreePicker`
- **Class:** `com.gsl.utils.Selenium.field.ExtTreePicker`
- **Pattern:** Native Selenium controller for ExtJS `custtreepicker` / floating `.x-tree-panel` dropdowns. Clicks the field trigger, iteratively expands collapsed parent tree nodes if needed, and clicks the matching `.x-tree-node-text` node.
- **Consumers:**
  - `LedgerAdd.selectGroup(String)` (`Group:*` in Add/Edit Ledger)

### 1.3 `Radio`
- **Class:** `com.gsl.utils.Selenium.field.Radio`
- **Pattern:** Scoped native radio-group selector (`Radio.selectYesNo(containerXpath, groupLabel, boolean)`), verifying `x-form-cb-checked` / `input.isSelected()`.
- **Consumers:**
  - `SubLedgerClassPanel` (`Is Marketplace`, `Recalculate Tax`, `Allow ERP to generate auto GST doc number?`)
  - `LedgerAdd` (`Sub Ledger Applicable`, `Site Applicable`)

### 1.4 Unified Sub-Ledger Window & Layout System
- **Classes:**
  - `SubLedgerMasterWindow` (L1 modal window)
  - `SubLedgerLayout` & `SubLedgerDomain.layout()` (declares active tabs & Finance sub-tabs per domain: `VENDOR`, `CUSTOMER`, `CHANNEL`, `SUB_LEDGER_OTHER`, `SUB_LEDGER_EMPLOYEE`)
  - `SubLedgerGeneralTab`, `SubLedgerProcurementTab`, `SubLedgerSalesTab`, `SubLedgerProductionTab`, `SubLedgerFinanceTab`, `SubLedgerUdfTab` (L2 tabs)
  - `DocumentSettingsPanel`, `PaymentSettingsPanel`, `LogisticsPanel`, `AgentDetailsPanel`, `CreditSettingsPanel`, `CreditVerificationPanel`, `ManufacturingSettingsPanel`, `RegistrationNumbersPanel`, `BankDetailsPanel`, `SubLedgerClassPanel`, `SubLedgerBillingDetailsPanel`, `SubLedgerShippingDetailsPanel` (L3 sections)
- **Rule:** Zero per-master page object copies. `CustomerAdd`, `ChannelAdd`, `SubLedgerOtherAdd`, `SubLedgerEmployeeAdd`, and `VendorAdd` all extend `SubLedgerMasterWindow` and share `SubLedgerSaveFlowSteps` + `SubLedgerDomainFiller`.

---

## 2. Reusable Test Harness, UI Specs & DB Data Resolution

### 2.1 `SubLedgerCreateTestSupport`
- **Class:** `com.tests.Procurement.Setup.SubLedgerCreateTestSupport`
- **Method:** `executeSubLedgerCreateTest(...)`
- **Pattern:** Parameterized test execution pipeline shared by `CreateVendor`, `CreateCustomer`, `CreateChannel`, `CreateSubLedgerOther`, and `CreateSubLedgerEmployee`:
  1. Lazy DB resolution inside `Resolve Test Data (DB)` step node
  2. `DbGatheringExtentLogger` + `SubLedgerExtentDescriptionLogger` (with foldable `Test Data` tree)
  3. `SessionManager.ensureLoggedIn(...)`
  4. Module navigation + `clickAdd()` + `verifyOnThisPage()`
  5. Scenario execution + `Assert.assertTrue(...)`

### 2.2 `SubLedgerDbRefResolver`
- **Class:** `com.gsl.utils.dataprovider.source.SubLedgerDbRefResolver`
- **Pattern:** Centralized JDBI master-reference resolver wrapped in `DbQueryBuffer.start()` / `DbQueryBuffer.flush()`. Resolves active `admcls`, `fingl`, `admcity`, `admcmptax`, `fintradegrp`, `purtermmain`, `saltermmain`, `salpricelistmain`, `salcreditrating`, Transporter (`clstype='T'`), Agent (`clstype='A'`), and existing `finsl.slid`.
- **Consumers:** `DbCustomerDataSource`, `DbChannelDataSource`, `DbSubLedgerOtherDataSource`, `DbSubLedgerEmployeeDataSource` (paralleling `DbVendorDataSource`).

### 2.3 `GenericSubLedgerUiSpec` & `SubLedgerUiSpecRegistry`
- **Classes:** `com.gsl.validation.ui.master.GenericSubLedgerUiSpec`, `SubLedgerUiSpecRegistry`
- **Pattern:** Derives `TabSpec`, `SubTabSpec`, and `FieldSpec` dynamically from `SubLedgerDomain` and `SubLedgerLayout`, avoiding duplicated UI spec classes for `CUSTOMER`, `CHANNEL`, `SUB_LEDGER_OTHER`, and `SUB_LEDGER_EMPLOYEE`.
