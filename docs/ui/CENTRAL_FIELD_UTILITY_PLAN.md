# Central field utility plan: one place per kind of data filling, shared across the whole application

Goal: every way of filling a field (dropdown, picker, text, date, checkbox, grid cell ...) is implemented **once**, parametrised (labels, scopes, **enum values passed in as parameters**), and reused by every module. Fields that exist on many screens (Owner Site, Cash/Bank, vendor/party selection, document scheme, date, reference, remarks) become **application-wide components**, not voucher-only code. Whenever a **new type of data filling** is met, the central utility is created first and then used.

Read with: [utility-layering](../conventions/utility-layering.md), [no-duplication](../conventions/no-duplication.md), [PAGE_COMPONENT_OBJECT_GUIDE](PAGE_COMPONENT_OBJECT_GUIDE.md) (native rule 4a, L4 controls), [DROPDOWN_OPTION_CONTRACT_GUIDE](DROPDOWN_OPTION_CONTRACT_GUIDE.md), [ENUM_AND_LABEL_STANDARDS](ENUM_AND_LABEL_STANDARDS.md).

> **Legend.** Items marked **(proposed)** do not exist yet. Everything else was read from the code on 2026-11-26.

## 1. Rules
1. **One implementation per mechanic.** A page object never contains its own "type, open boundlist, click option" code; it calls the central control.
2. **New kind of filling => central utility first.** Before writing an inline fill for a control type the framework has not handled (a spinner, a date picker, a tag input, a new picker), create the control in the central layer with parameters, unit/dry-run proof and read-back, then use it. The page code stays one line.
3. **Parametrise, do not hard-code.** The control receives the container scope, the label, the strategy and the **value as a parameter**: for a fixed dropdown the value is an enum constant (`FixedOption`), for a master lookup a string resolved from DB/API. Labels come from the caller (domain label source), never from a `static final` inside the control.
4. **Promote common fields.** A field that appears in more than one module lives in an application-wide component and is configured by labels/strategy; module classes compose it.
5. **Generic mechanics stay domain-free** ([utility-layering](../conventions/utility-layering.md)): inputs are primitives, enums that implement a generic interface, collections and functional interfaces; no `VoucherDomain`, DTOs or Finance enums imported into the mechanics.
6. **Native only** ([PAGE_COMPONENT_OBJECT_GUIDE](PAGE_COMPONENT_OBJECT_GUIDE.md) 4a): clicks/keys on DOM xpaths, read-back after every write, JS only for passive waits/reads.
7. **Every control can also read** (value, enabled/read-only, the option list) so the same code serves filling, read-back, UI validation and the drift/default contracts.

## 2. What exists today (read 2026-11-26)
| Area | Reality |
|---|---|
| Voucher-level centralisation | `VoucherDomain` (`com.gsl.enums`) feeds labels and column headers through `VoucherDocumentLabels` (`getLabelDate()`, `getLabelReference()`, `getLabelCashBank()`, `getLabelRemarks()`, `getDateFieldId()` ...) and hooks (`getSubLedgerColumnHeader()`, `getPaymentDrawnOnLabel()`); `VoucherDocumentInformationBase` (template `fillCommonFields`) sets doc scheme, date, reference, remarks, cash/bank. **Owner Site has no label getter**: `OWNER_SITE_LABEL_TEXT = "Owner Site:"` is hard-coded in the Base and Owner Site is **read-only** there (`getOwnerSite()`, `validateOwnerSiteUi`). |
| Generic, domain-free helpers | `SeleniumUtils.fillAndVerifyCommit(label, value, action, readback)` (3 attempts, `AssertionError`), `actAndConfirmStable(...)`, `clickBoundlistOptionAcrossPages(root, option, tag[, beforeClick])` (pages the list, up to 50 pages, re-expands a collapsed picker); `ExtJsUtils.setExtJsRadio/YesNo/selectExtJsRadio`; `WaitUtils`; `ActionUtils` (mouse/keys). No text-field, checkbox, spinner or date helper. |
| Duplicated combo code | **Seven verbatim private `setCombo(By, label, value)` copies** (`SubLedgerProcurementTab`, `SubLedgerSalesTab`, `SubLedgerFinanceLedgersSubTab`, `SubLedgerFinanceStatutorySubTab`, `SubLedgerFinanceTdsSubTab`, `SubLedgerClassPanel`, `SubLedgerGeneralInformationPanel`) plus City-combo variants (`SubLedgerBillingDetailsPanel`, `SubLedgerShippingDetailsPanel`): Ext-first with native fallback (against the native rule). About **6-7 different mechanics**: JS store injection; type + boundlist option; popup grid picker (`CashBankPopup`); grid-cell editor with paging (`GeneralVoucherExpenseIncomeDetail.setGeneralLedger/setSubLedger`, `VoucherSubLedgerInformationBase.setSubLedgerNameNative` - **two copies of the same mechanic**, `ReferenceSiteWiseFIFOPopup.selectReferenceSiteInCombo` a third); ad hoc per-field xpaths (`ItemAddOthers` ~10 setters, `ItemAddGeneral`, `GoodsReceiveChallanGeneral`); trigger + boundlist (`AddAccountClassPage.selectClassType`); enum label + boundlist (`PaymentInformationPopup.selectPaymentMode(PaymentSelectionType)`, the closest existing model of "enum passed as parameter"). `x-boundlist` xpaths are hard-coded in 8 page classes (about 24 occurrences). |
| Owner Site | two UI implementations: voucher read/validate (`VoucherDocumentInformationBase`) and **set/get in `GoodsReceiveChallanGeneral.setOwnerSite`** (own label xpath, hard-coded `lastSiteType="OS-OO-CM"` with a "NEED TO FIX" comment, proceeds through `DocumentMessageBox`). `ItemAdd*`, `AddAccountClassPage` and the sub-ledger panels have none. |
| Cash/Bank | UI only in `VoucherDocumentInformationBase` + `CashBankPopup` (`pages/pagecomponent/Finance/Common`), shared by AP/AR/GV. |
| Party / vendor / sub-ledger / GL | `VoucherSubLedgerInformationBase`, `GeneralVoucherExpenseIncomeDetail`, `ItemAddOthers.setvendorname/setSubLedger/setGeneralLedger`, `GoodsReceiveChallanGeneral.setVendor`, `SubLedgerFinanceLedgersSubTab`: five families of the same idea. |
| Where shared code lives | `pages/pagecomponent/Common/` contains only `subledger/`; `pages/Common/DocumentMessageBox`; `pages/pagecomponent/Finance/Common/{CashBankPopup,CashBankParent,TdsNamePopup,...}`; generic mechanics in `com.gsl.utils.Selenium` (no domain imports). Caveat: `SeleniumUtils` imports `LogCategory`/`ElementMeta` from the reports layer. |

## 3. Proposed layers
```
L-A  MECHANICS (generic, domain-free)        com.gsl.utils.Selenium.field            (proposed package)
     LabeledFieldLocator   one locator factory: scope + label + widget  ->  By      (today copied in VoucherDocumentInformationBase and GRC)
     TextField · Memo · Checkbox · Radio · Spinner · DateField · Combo · GridCell
     Combo strategies:  TypeAndPick | PopupGridPicker | GridCellEditor              (wrap fillAndVerifyCommit / clickBoundlistOptionAcrossPages / actAndConfirmStable)
L-B  APPLICATION-WIDE FIELDS (carry meaning)  com.gsl.pages.pagecomponent.Common.fields (proposed package)
     OwnerSiteField · CashBankField · PartyPickerField (vendor/customer/sub-ledger; header or grid) · DocumentSchemeField
     DocumentDateField · ReferenceField · RemarksField · SiteField · LookupField (trade group, tax region ...) · YesNoField
L-C  DOMAIN ADAPTERS                          VoucherDocumentInformationBase, GoodsReceiveChallanGeneral, SubLedger* panels, ItemAdd*
     compose L-B/L-A; supply labels (VoucherDomain / their own label enum); contain no mechanics
```
Rule of placement: *mechanics that need no business meaning* -> L-A; *a field that is the same on several screens* -> L-B (configured by labels); *what differs per module* (which fields, their order, domain labels) -> L-C.

## 4. API shape: values and labels are parameters (proposed)
```java
// L-A: generic contract implemented by contract enums (see DROPDOWN_OPTION_CONTRACT_GUIDE)
interface FixedOption { String label(); String dbCode(); default boolean isUiDefault() { return false; } }

// L-A: one entry point, strategy chosen by the caller, value passed in
Combo combo = Combo.of(scope, label).using(TypeAndPick.within(boundlistRoot));
combo.select(VendorMarkdownOnItem.RSP);                       // fixed list: enum constant passed as parameter
combo.select("Hena Embroidery");                              // master lookup: string resolved from DB/API
<E extends Enum<E> & FixedOption> void select(E option);      // writes the label natively, reads back, verifies
<E extends Enum<E> & FixedOption> Contract check(Class<E> options);  // passive: live options + selected default vs the enum (NEW_IN_APP / MISSING_IN_APP / DEFAULT_CHANGED)
String selected(); Set<String> options(); boolean enabled();  // reads for UI validation and DB comparison

// L-B: labels come from the caller, never static inside the control
OwnerSiteField owner = OwnerSiteField.of(scope, labels.ownerSite());   // labels = VoucherDomain / GRC label source
owner.select("Hena Embroidery"); String current = owner.selected(); owner.validateUi(level, state);
```
Parameter conventions: **scope** (window container xpath), **label** (from the caller's label enum/interface), **strategy**, **value** (enum constant or string), a small **context** for log tag/`LogCategory`/retry count; fluent returns; blank/`null` value = "leave untouched" (default option, [DROPDOWN_OPTION_CONTRACT_GUIDE](DROPDOWN_OPTION_CONTRACT_GUIDE.md) 3b); never a DTO or `VoucherDomain` in L-A.
`VoucherDocumentLabels` (the existing label interface that `VoucherDomain` implements) is the model for **label sources**: add `getLabelOwnerSite()` (default `"Owner Site:"`) so Owner Site stops being a hard-coded `static final`, and let GRC and other modules supply their own label source.

## 5. Procedure when a new kind of data filling appears
1. **Search L-A / L-B** (and the catalogue below) for an existing control that fits.
2. **If none, stop and create the central control first**: choose the level (mechanic = L-A, shared field = L-B), define the parameters (scope, label, strategy, value type), implement it natively with read-back and passive read methods, add a unit/dry-run proof and an entry in the catalogue.
3. **Use it from the page/component** in one line; delete any inline copy you were about to write.
4. **Record** the control in the catalogue and in `docs/ui/UI_COMPONENTS_GUIDE.md`; mention the parameters.
5. **Never** extend a domain class (`VoucherDocumentInformationBase`, a page) with a generic mechanic, and never copy a control into a second module.

## 6. Catalogue of application-wide fields (target homes)
| Field | Seen in | Central home (proposed) | Mechanic | Values from |
|---|---|---|---|---|
| Owner Site | voucher (read-only), GRC (set/get) | `OwnerSiteField` (L-B) | type + pick, site-type confirmation popup option | DB/API site master |
| Cash/Bank | AP, AR, GV | `CashBankField` (L-B) over `CashBankPopup` | popup grid picker | DB/API ledger master |
| Party (vendor/customer/sub-ledger) | voucher grid, GV, Item, GRC, sub-ledger Ledgers | `PartyPickerField` (L-B), header and grid modes | type + pick / grid-cell editor | DB/API party master |
| General ledger | GV, Item | `LedgerPickerField` or `PartyPickerField` mode | grid-cell editor / type + pick | DB/API |
| Reference site | voucher sub-ledger grid, FIFO popup | `SiteField` | grid-cell editor | DB/API |
| Document scheme / voucher no | voucher, GRC | `DocumentSchemeField` | type + pick | DB/API doc schemes |
| Document date / instrument date | voucher, payment popup | `DocumentDateField` | type, TAB, read-back | test data (date) |
| Reference, remarks/narration | voucher, GV ledger narration | `ReferenceField`, `RemarksField` | `fillAndVerifyCommit`, narration popup | test data |
| Trade group, tax region, purchase/sales term, price list | GRC, sub-ledger tabs, Item | `LookupField` | type + pick | DB/API masters (not enums) |
| Fixed dropdowns (Markdown on Item, round-off, Due Date Basis, Class Type ...) | Vendor, Account Class | `Combo` + contract enum | type + pick | **enum constant passed in** |
| Yes/No, radio | voucher, sub-ledger | `YesNoField` / `Radio` (wrap `ExtJsUtils.setExtJsRadio`) | native click + read-back | boolean / enum |
| Checkbox, spinner, text, memo | sub-ledger tabs, Production, UDF | `Checkbox`, `Spinner`, `TextField`, `Memo` (L-A) | native + read-back | test data |
| Company, OU, financial year, currency | not selected through UI code today | create on first need (procedure 5) | - | - |

## 7. Migration plan (each phase: smallest run of the affected scenarios only)
| Phase | Work | Why first |
|---|---|---|
| P0 | `FixedOption` interface; `LabeledFieldLocator`; `Combo` with the `TypeAndPick` strategy wrapping `fillAndVerifyCommit` + `clickBoundlistOptionAcrossPages` (no JS); read methods; unit/dry-run proof; option-contract check (`check(Class)`) | foundation, no module changes |
| P1 | Replace the 7 `setCombo` copies and the City/Class Type variants with `Combo`; remove the Ext-first/native-fallback pattern | biggest duplication, removes the native-rule violations; deprecate `ExtJsUtils.setExtJsComboByLabel/ByName` |
| P2 | Owner Site: `getLabelOwnerSite()` on the label interface, `OwnerSiteField` (set/get/validate), used by `VoucherDocumentInformationBase` (read/validate, and set where editable) and `GoodsReceiveChallanGeneral` (drop the duplicated xpath and the hard-coded `lastSiteType`, `TODO(verify)` how the site type is determined) | first cross-module field |
| P3 | `CashBankField`, `PartyPickerField` (merge `setSubLedgerNameNative` and `GeneralVoucherExpenseIncomeDetail.setSubLedger/setGeneralLedger`, `ItemAddOthers`, `GoodsReceiveChallanGeneral.setVendor`), `DocumentSchemeField` | removes the voucher-only silo |
| P4 | `GridCell` strategy (double-click -> type -> pick -> read back) for reference site and TDS/ledger grids; remove script openers from `JavascriptExecutorUtils` | native rule for grids |
| P5 | `Checkbox`, `Spinner`, `DateField`, `TextField`, `Memo`; Item/GRC setters; catalogue update; CPD/grep gate in CI | long tail |
Guards: a grep gate (`setExtJsCombo`, `Ext.ComponentQuery`, `x-boundlist` literals outside `com.gsl.utils.Selenium.field`) and the CPD report trending down; each migrated class keeps its public method names so tests do not change.

## 8. Risks and open points
- Label drift between modules (`Voucher No.:` vs `Receipt No.:`, `Cash/Bank:`): labels are parameters from a label source, as `VoucherDocumentLabels` already does.
- `SeleniumUtils` depends on the reports layer (`LogCategory`, `ElementMeta`): keep them as parameters/context so L-A stays domain-free.
- Paged boundlists: reuse `clickBoundlistOptionAcrossPages` (50-page cap) and make the cap a parameter.
- Owner Site selection in GRC triggers a site-type popup (`DocumentMessageBox.clickProceed()`); how other screens behave is `TODO(verify)`.
- Strategies that are native but fragile on some screens (popup pickers with stale rows): keep `actAndConfirmStable` inside the strategy.

## 9. Done when
- [ ] The field's filling exists once in L-A/L-B; the page calls it in one line with parameters (scope, label, enum/string value).
- [ ] A new kind of filling was added to the central layer first, with read-back and read methods, and recorded in the catalogue.
- [ ] No new `setCombo`-style private copy, no inline `x-boundlist` xpath in a page class, no Ext call that drives the UI.
- [ ] Fixed dropdowns pass the contract enum; master lookups pass strings from DB/API.

## Source of Truth
`com.gsl.enums.VoucherDomain`, `com.gsl.pages.enums.Finance.Operations.Common.VoucherDocumentLabels`, `VoucherDocumentInformationBase`, `VoucherSubLedgerInformationBase`, `GeneralVoucherExpenseIncomeDetail`, `GoodsReceiveChallanGeneral`, `CashBankPopup`, `PaymentInformationPopup`, `ItemAddOthers`, `SeleniumUtils` (`fillAndVerifyCommit`, `actAndConfirmStable`, `clickBoundlistOptionAcrossPages`), `ExtJsUtils`, the seven `SubLedger*` `setCombo` copies, `docs/conventions/utility-layering.md`, `docs/conventions/no-duplication.md`.

## Status
Partially Verified: the current-state tables come from reading the classes above on 2026-11-26 (an exploration pass); every control, package, interface and migration phase here is a **proposed design**; nothing was run.

## Last Reviewed
2026-11-26

## Known Gaps
How Owner Site and site types behave on screens other than voucher and GRC; whether Item screens can share `PartyPickerField` unchanged; the exact set of `VoucherDocumentLabels` members to promote to a generic label interface; ownership of the CI grep gate.
