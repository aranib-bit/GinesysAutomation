# Test Description and the Test Data Box (how the report names a test and shows its data)

Two things a reader sees first in every report node: the **test title/description** (built from the test case id, the scenario and the data) and the **Test Data box**. This guide documents how Finance Voucher builds them today, the convention a new test must follow, and the **proposed** structure for large data sets (Vendor, Item): sub-boxes per tab, panel and section.

## Part 1. Test case naming and the Test Description

### 1.1 How Finance Voucher forms the title (read 2026-11-26)
`TestListener` (before the test body) builds the Extent node name:
| Case | Title | Description |
|---|---|---|
| Data-driven row | `[<TestCaseId>-<NN>] <sentence> [i/n]` where `<TestCaseId>` is the `@TestCaseId` value, `<NN>` the invocation index (`%02d`), `i/n` the row position | the **rich name**: a compact token string, e.g. `SEL_DOC | [Cash GL] | Customer(System) | 1SL-1Doc | Amt:FULL | Grid:EQUAL | Pmt:CASH` |
| Single run | `[<TestCaseId>] <sentence>` | none |
Source of each part: `@TestCaseId` (`<MOD>-<ENTITY>-<OP>[-VARIANT]`, see [naming-conventions](../conventions/naming-conventions.md)); `DomainReporter.buildSentence(dto)` -> the sentence; `DomainReporter.buildRichName(dto)` -> the token string. **Title priority:** sentence, then rich name, then the `@Test` description, then the method name. The listener runs before data is loaded, so the sentence must be derivable from the placeholder DTO (scenario enum, fixture options, `testcasename`).

### 1.2 How the sentence is built (mapping scenario -> description)
| Domain | Builder | Mapping |
|---|---|---|
| AR voucher | `ArVoucherDescriptionBuilder` | **Negative / boundary:** `switch (scenarioType.name())` returns a fixed sentence (`NEG_BLANK_CASHBANK` -> "Verify that saving without a Cash/Bank GL shows a 'Cash/Bank is required' validation error."). **Positive:** parse the `testcasename` tokens (`SEL_DOC`, `[Cash GL]`, `Customer(System)`, `Amt:FULL`, `Pmt:CASH`) into "Verify that an AR Voucher is created successfully using Cash Ledger and a System-defined Customer Sub Ledger with Select Document Adjustment and Cash Payment." Unknown tokens are skipped |
| AP voucher | `ApVoucherDescriptionBuilder` | same approach as AR |
| General voucher | `GeneralVoucherDescriptionBuilder` | no token convention: `NegativeValidation` / expected outcome / operation mode (create, revert, edit, delete) and `GeneralVoucherFixtureOptions` give the sentence ("created" vs "reverted" from the operation, closed-period rejection sentences, edit-target sentences) |
| Sub-ledger masters | `SubLedgerDomainReporter` | sentence = "Create <Entity> — <id> (<name>)" (does **not** say which scenario or coverage level); rich name = `testcasename` |
The **Expected Results** table sits next to it (`*ExtentDescriptionLogger`, `VoucherExtentDescriptionLogger.expectedRows`).

### 1.3 Convention for a new test
1. **Title** `[<TestCaseId>-<NN>] <sentence> [i/n]`; the sentence starts with "Verify that ..." and states entity, action, the distinguishing condition and the outcome. Positive: "Verify that <entity> is <created/edited/...> successfully with <coverage and variant phrase>". Negative: "Verify that <trigger> shows '<exact message>'" (message from the message enum, never retyped).
2. **Use the coverage vocabulary** of [SCENARIO_NAMING_AND_COVERAGE_GUIDE](../data/SCENARIO_NAMING_AND_COVERAGE_GUIDE.md) (UI-mandatory fields only, business-mandatory, tab full, all fields) so the description tells how deep the test goes; for role/profile scenarios state the capability under test, not a role name.
3. **Rich name tokens** (description) use `Key:VALUE` or `[label]` tokens in a fixed order; every token has a phrase in the sentence builder; unknown tokens are skipped, never printed raw.
4. **Deterministic and early:** derivable at DataProvider time from the scenario and fixture options; no DB read to build the title.
5. **Same words everywhere:** title, Expected Results and Test Data labels use the label enums that the UI uses.
6. A masters builder must include the scenario/coverage in the sentence (today it does not).

### 1.4 Risk: the mapping is a string switch
`ArVoucherDescriptionBuilder.buildNegativeDescription` switches on **constant names as strings**. Renaming a scenario constant does not fail compilation; the `default -> null` branch silently drops the sentence and the report falls back to the rich name or method name. Any rename ([SCENARIO_NAMING_AND_COVERAGE_GUIDE](../data/SCENARIO_NAMING_AND_COVERAGE_GUIDE.md) section 6) must update these switches in the same change. **Proposed fix:** put the sentence on the scenario enum itself (`description()` in the proposed `ScenarioMeta`) so the mapping is data, not a switch, and add a unit test that every scenario constant has a non-blank description.

## Part 2. The Test Data box

### 2.1 Today
- **Vouchers:** `VoucherExtentDescriptionLogger.logHeaderTable` -> `<b>Test Data — Header</b>` + one `Field | Value` table (Scenario, TestCase ID/Name, Owner Site, Cash/Bank GL, Doc Scheme, Doc Date, Reference, Remarks, extras, Payment Info Warning); grid rows and payment info are separate tables; the same rows feed the coverage workbook ("Test Details" sheet) through `headerRows(data)`.
- **Masters:** `SubLedgerExtentDescriptionLogger.log` renders **one flat table** `Test Data — <tcId> (<scenario>)` with about 16 fields (ID, name, alias, class, ledger, contact, mobile, address, city, pincode, PAN, GST, GSTIN, TDS applicable); blank values show as empty cells; only a fraction of the Vendor tabs is shown. `AccountClassExtentDescriptionLogger` is similar.
- Rendering helpers exist: `ExtentLogger.infoTable/infoLabeledTable/infoHtmlOnChildNode`, `FoldableSectionRenderer` (`foldableSection`, `foldableTable`, `foldableTableWithSummary`, `tableHtml`, widths).
A Vendor or Item has dozens of fields over six tabs and many sections; one flat box is unreadable.

### 2.2 Target structure (proposed)
One **Test Data** container, three levels at most:
```
Test Data
 ├─ Identity            Scenario, TestCase ID/Name, data source (Excel/DB/API), seed, generated-field note      (always open)
 ├─ General  (12 set, 3 default)                                                                              (open)
 │    ├─ Information       Company Type | Industry Type | Product Type | ...
 │    ├─ General           Class Name | Class Type | AR Ledger [name] | Transporter | Remarks
 │    └─ Billing Details   Contact Person | Mobile | Address | City | ...
 ├─ Procurement (9 set, 6 default)                                                                            (collapsed)
 │    ├─ Item Settings / Price Settings / Order Settings / Payment Settings / Document Settings / Incoming Logistics
 ├─ Sales · Finance (Statutory > Registration Numbers, Bank Details; Ledgers; General Ledger grids; TDS grids) · Production · User Defined Fields
 └─ Grids / rows       one sub-box per grid, one row table per grid row ("Row 2")
```
Rules:
1. **Mirror the UI.** Boxes follow the page-component hierarchy Window -> Tab -> Section/Sub-tab -> Field ([PAGE_COMPONENT_OBJECT_GUIDE](../ui/PAGE_COMPONENT_OBJECT_GUIDE.md) section 1) in UI tab order, with the same titles as the label/section enums (`SubLedgerSectionTitle`, tab enums). The structure comes from the layout, not from a hand-written list per test.
2. **Show only what the test set**, plus one summary line per box: `<n> set, <m> left at UI default`. Untouched fixed-dropdown fields are listed compactly with their UI default ([DROPDOWN_OPTION_CONTRACT_GUIDE](../ui/DROPDOWN_OPTION_CONTRACT_GUIDE.md) 3b), because that default is what the DB will be expected to contain.
3. **Columns:** `Field | Value | Source` where Source is `Excel`, `DB`, `API`, `Generated` or `Default`; generated values carry the seed once in Identity ([FAKE_DATA_GUIDE](../data/FAKE_DATA_GUIDE.md)).
4. **Clean values:** never `null`/empty strings; dates and amounts formatted like the UI (`DATE_FMT`, `fmtAmount`, `report.amount.numbering.locale`); codes show `value (name)`; secrets and tokens masked (`SensitiveDataMasker`); long text trimmed with a marker; no raw JSON.
5. **Foldable:** first tab open, others collapsed; each box uses `FoldableSectionRenderer` with a title and the summary line; fixed column widths (`WIDTHS_*`); no more than three nesting levels (tab > section > table).
6. **Inputs only.** The box shows what the test enters; outcomes belong to Expected Results and Actual Results.
7. **One renderer, domain adapters** (utility-layering): a generic renderer in `com.gsl.reports` takes a small tree (`DataNode(title, summary, rows | children)`); each domain (Vendor, Item, voucher header/grid, Account Class) builds the tree beside its domain code, so no domain type leaks into the renderer.
8. **Large grids:** one sub-box per grid, one table per row; beyond a configured row count show the first rows and "n more" (a `report.testdata.*` key is proposed; do not hard-code the limit).
9. Vouchers keep `Test Data — Header` as the first box (the coverage workbook reads those rows); nest grid and payment boxes under the same container.

### 2.3 For Item and Vendor
- **Vendor:** tabs General, Procurement, Sales, Finance (Statutory, Ledgers, General Ledger, TDS), Production, User Defined Fields from the Vendor catalogue; sections as in PAGE_COMPONENT_OBJECT_GUIDE section 3.
- **Item:** tabs follow the `ItemAdd*` page components (`ItemAddPricing`, `ItemAddInventoryTracking`, and the others, `TODO(verify)` the full list); prices come from generated or Excel data (note that `ItemAddPricing` still generates inside the page, see FAKE_DATA_GUIDE).

### 2.4 Current state vs proposed
| Item | State |
|---|---|
| Voucher header table, grid and payment tables, coverage workbook reuse | Exists |
| Master flat table (about 16 fields) | Exists, too small and flat for Vendor/Item |
| Foldable/table rendering helpers | Exist (`FoldableSectionRenderer`, `ExtentLogger`) |
| Generic tree renderer, Source column, set/default summary, per-tab/section boxes, `report.testdata.*` keys | **Proposed**, not implemented |
| Scenario `description()` instead of the string switch | **Proposed** |

## Part 3. Wiring into a new test
Do this in [NEW_TEST_FROM_SCRATCH_GUIDE](../ai/NEW_TEST_FROM_SCRATCH_GUIDE.md) Step 7c: write the sentence builder (or the scenario `description()`), the rich-name tokens, the Test Data tree adapter for the domain, register the reporter (see [ACTUAL_RESULTS_GUIDE](../ai/ACTUAL_RESULTS_GUIDE.md) case B/C), then check the node on one positive and one negative run.

## Anti-patterns
Printing raw `null`/empty rows; one 100-row flat table; labels retyped instead of taken from enums; a title built from DB data; a string switch on enum names without a test; a masters sentence that omits the scenario; domain types imported into the generic renderer; hiding untouched defaults entirely.

## Source of Truth
`com.gsl.listeners.TestListener` (title/description), `com.gsl.reports.*DescriptionBuilder`, `*ExtentDescriptionLogger`, `VoucherExtentDescriptionLogger`, `contract.DomainReporter`, `FinanceDomainReporter`, `master.SubLedgerDomainReporter`, `FoldableSectionRenderer`, `ExtentLogger`.

## Status
Partially Verified: title format, builders and current boxes read from code; the tree renderer, Source column, summary lines and `description()` are **proposed**.

## Last Reviewed
2026-11-26

## Known Gaps
No generic tree renderer; master sentence omits scenario/coverage; string-switch mapping unguarded by a test; Item tab list and AP builder details not read in full (`TODO(verify)`); `report.testdata.*` keys do not exist; coverage workbook impact of restructuring the header table not assessed.
