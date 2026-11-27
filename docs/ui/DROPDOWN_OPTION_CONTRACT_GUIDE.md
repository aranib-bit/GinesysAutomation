# Fixed dropdown values: enum + option contract + drift notification

When a screen has a dropdown whose list is **fixed by the application** (for example Vendor > Procurement > Price Settings > *Markdown on Item*: Basic Rate (Last Purchase), Effective Rate (Last Landing Cost), Standard Rate (User Defined), WSP (Wholesale Price), RSP (Retail Sale Price), MRP (Maximum Retail Price)), the framework must model it as a **Java enum** and must **notice immediately** when the application adds, removes or renames an option.

Read with: [ENUM_AND_LABEL_STANDARDS](ENUM_AND_LABEL_STANDARDS.md), [PAGE_COMPONENT_OBJECT_GUIDE](PAGE_COMPONENT_OBJECT_GUIDE.md) (native-UI rule 4a), [UI_VALIDATION_STANDARDS](UI_VALIDATION_STANDARDS.md), [NEW_TEST_FROM_SCRATCH_GUIDE](../ai/NEW_TEST_FROM_SCRATCH_GUIDE.md).

> **Legend.** Items marked **(proposed)** do not exist in the repo yet. Everything else was read from the code on 2026-11-26.

## 1. The rule
1. **Every fixed list = one enum**, in `com.gsl.pages.enums.<Module>.<Area>` (UI-text enums live there) or `com.gsl.enums` (data-driven option enums such as `ItcEligibilityType`, `PaymentSelectionType`). Tests, DTOs, Excel and page methods use the enum; **never** a `String` field, a literal in a page method, or a local `List` constant in a test (today's `AccountClassLifecycle.EXPECTED_CLASS_TYPES` is the anti-example).
2. **The enum is the expected-option contract.** Its constants are exactly the options the application shows. The framework compares the enum with the live list (section 4), so any difference is reported, not silently ignored.
3. **Master/DB-driven lists are not enums.** Trade Group, Purchase Term, Tax Region, ledgers, sites, TDS names and similar come from masters and are resolved from the DB/API at run time (see section 2). Putting them in an enum freezes data that legitimately changes per environment.

## 2. Fixed list or master lookup? (decide per dropdown)
| Question | Fixed list -> enum | Master lookup -> not an enum |
|---|---|---|
| Who defines the options? | the application code (same in every environment) | users/administrators in master data (differs per environment/tenant) |
| Example | Markdown on Item, round-off mode, Due Date Basis, Overdue Action, Credit Rule violation depends on, TDS source, Class Type | Trade Group, Purchase Term, Tax Region, Purchase/Sales Ledger, Price List Name |
| Test data source | enum constant (Excel holds the enum key) | DB/API resolution (`testdata.source`), Excel only for explicit names |
| Drift check | exact option-set comparison (section 4) | "value must exist" check against the lookup, no set comparison |
| Hybrid (closed set with a DB code) | enum with `dbCode`, like `PaymentSelectionType` (`CHEQUE("Cheque","C")`) | - |

## 3. Enum shape (follow the existing option enums)
Reference: `com.gsl.enums.ItcEligibilityType` and `PaymentSelectionType`.
```java
// proposed enum for the Vendor screen (labels copied from the screenshot; dbCode, if any, is TODO(verify))
public enum VendorMarkdownOnItem {
    BASIC_RATE("Basic Rate (Last Purchase)"),
    EFFECTIVE_RATE("Effective Rate (Last Landing Cost)"),
    STANDARD_RATE("Standard Rate (User Defined)"),
    WSP("WSP (Wholesale Price)"),
    RSP("RSP (Retail Sale Price)"),
    MRP("MRP (Maximum Retail Price)");

    private final String label;                       // EXACT on-screen text (the option's data-qtip / text)
    VendorMarkdownOnItem(String label) { this.label = label; }
    public String label() { return label; }
    @Override public String toString() { return label; }
    public static VendorMarkdownOnItem fromExcel(String v, String file, String sheet, String column) { /* case-insensitive on label; unknown/blank => IllegalArgumentException listing values() */ }
}
```
Rules: `label()` is the exact visible text (including brackets); keep the order of the application's list (it lets the check report order drift); `fromExcel`/`fromLabel` throws an error that lists the allowed values and never maps an unknown value to a default; Excel stores the enum key and `ExcelEnumValidator` (already generic) rejects anything else; add a converter in `com.gsl.converter` only if the DTO is mapped by ZeroCell; add a tiny unit test (labels unique and non-blank, `fromLabel(label()) == constant`).

## 3-bis. One central dropdown utility (values passed in as parameters)
Dropdowns are handled by a single central control, not per page: `Combo.of(scope, label).select(<enum constant>)` for a fixed list (the enum implements a generic `FixedOption` contract: `label()`, `dbCode()`, default flag), a string for a master lookup; the same control reads the selected value, the live option list and the enabled state, and runs the option-list / default contract check against the enum class. Design, strategies and migration of the existing duplicated code: [CENTRAL_FIELD_UTILITY_PLAN](CENTRAL_FIELD_UTILITY_PLAN.md) sections 3-4 and 7. Until it exists, do not add another private `setCombo`: build the control centrally first.

## 3a. Three representations, one enum (UI label, DB short code, Excel key)
The application usually **stores a short code** in the database for what the user sees as a long label (existing precedents: `PaymentSelectionType` `CHEQUE("Cheque","C")`, `NEFT_RTGS("NEFT/RTGS","R")`, `CASH("Cash","H")`; `GlAccountType` A/L/I/E in `fingl.type`; `SubLedgerDomain.clsType` S/O/E/C/H). The enum therefore carries all three, so the UI value, the saved DB value and the test data can never drift apart:
| Representation | Where it is used | Enum member |
|---|---|---|
| **Excel key** | scenario data (what the test chooses) | the constant name (`RSP`), validated by `ExcelEnumValidator` |
| **UI label** | what the test selects/reads on screen | `label()` = exact option text (`RSP (Retail Sale Price)`) |
| **DB short code** | what the application saves in the table column | `dbCode()` (e.g. `"R"`) |
```java
// proposed: VendorMarkdownOnItem gains the stored code (the real codes and the column name are TODO(verify) against the live DB)
BASIC_RATE("Basic Rate (Last Purchase)", "TODO(verify)"), ... RSP("RSP (Retail Sale Price)", "TODO(verify)"), MRP("MRP (Maximum Retail Price)", "TODO(verify)");
public String dbCode() { return dbCode; }
public static Optional<VendorMarkdownOnItem> fromDbCode(String code) { /* non-throwing; unknown/null => empty, never a default */ }
```
**DB validation rule (every enum-coded field):** the validator reads the saved column and asserts `column.equals(expected.dbCode())` (soft, in the right level), and the report shows both with the name in brackets, e.g. Expected `R  (RSP (Retail Sale Price))`, Actual `R  (RSP (Retail Sale Price))` ([DATABASE_GUIDELINES](../data/DATABASE_GUIDELINES.md) 8.1a); a saved code that is **not in the enum** renders `X  (unknown code)` and is an `UNKNOWN_DB_CODE` FAIL row (a second drift signal: the application started saving a new code). Deposit the raw code in the Actual Results holder **before** asserting. Never translate UI to DB with `if/switch` on strings inside a validator, and never compare a long label with a short code. Where a master/lookup table lists the valid codes, compare its set with the enum codes as well (`TODO(verify)` per field). `dbCode` values and the physical column names for the Vendor settings (Markdown on Item and the other Price/Item/Order/Payment settings) are **unknown today** (no such field exists in the framework): read them from the live schema before writing the enum.
Enum unit test: labels unique and non-blank, **codes unique and non-blank**, `fromLabel(label()) == c` and `fromDbCode(dbCode()).get() == c`.

## 3b. The UI default option: pre-selected, and saved when the test changes nothing
Many dropdowns open with an option **already selected** by the application (seen on the Vendor screens: Populate Item Basic Price = `As per below definition`, round-off combos = `Upper Round Off` / `Upper Value`, Due Date Basis = `Entry Date`, Overdue Action = `No Restriction`, Credit Rule violation depends on = `None`, Markdown on Item = `RSP (Retail Sale Price)` as shown on the Edit screen, GST Category = `Unregistered`; which of these are preselected on **Add** and not only shown on Edit is `TODO(verify)`). If the user (or the test) does not touch the control, **that default is what gets saved**. The framework must therefore model the default and verify it end to end.
1. **The enum marks the application default.** Exactly one constant is the UI default (or none, if the list opens blank). Proposed accessors: `uiDefault()` (returns `Optional<E>`) and `isUiDefault()`. Defaults are application behaviour, so they live in the enum, not in DTO defaults, Excel or page methods. Enum unit test: at most one default; the default has a non-blank `dbCode()`.
2. **Blank-form default check.** On the blank Add form, read the **selected** value of the combo passively (the input value / the selected `x-boundlist` item) and assert it equals the enum's UI default. Differences are rows in the same contract check as the option list: `DEFAULT_CHANGED` (the application preselects something else), `NO_DEFAULT_IN_ENUM` (the application preselects a value but the enum declares none) or `DEFAULT_MISSING_IN_APP` (the enum has a default but the combo opens blank).
3. **"Leave untouched" is explicit in scenario data.** For a fixed-dropdown DTO field a `null`/blank value means **do not touch the control**: no click, no typing, and no silent substitution (VR-19). The expectation is computed, never hard-coded: `expected = dto.value != null ? dto.value : Enum.uiDefault().orElseThrow()`. Provide, for every important dropdown, a scenario that changes nothing ("defaults saved") and a scenario that selects a non-default value, so both paths are covered.
4. **Read back before Save.** For an untouched field read the displayed selected value and assert it equals the default (guards "default shown, something else saved").
5. **DB validation for untouched fields.** Assert the saved short code equals `expected.dbCode()` where `expected` is the chosen value or, if untouched, the default; show `label (code)` and the note `default (not changed by the test)` in the Expected cell so a reviewer sees why. An application that stops saving the default (column null or another code) is a FAIL with that explanation.
6. **Master/DB-driven lists** have no enum default: if such a combo is preselected by the application, that is read from the screen (or the master) at run time and compared with the DB, not coded.

## 4. Drift detection: how a changed or new value is noticed (the plan)
Layers, from cheapest to widest. Only layer 5(a)/(b) exist today.

1. **Contract check in every run (proposed `UiComponentValidator.validateOptionSet(componentKey, comboInput, Class<E> contract)`).** Open the combo with a native click, read the live options as a passive DOM read (`td[@data-qtip]` of the visible `x-boundlist`; all pages if the list is paged, as `SeleniumUtils.clickBoundlistOptionAcrossPages` does), press Escape, wait for the list to close; then compare **exact sets in both directions** and emit one `UiValidationFailure` row (`component`, `property=options`, `expected`, `actual`, `Status`):
   - `NEW_IN_APP: <options>`: the application added a value the enum does not have -> **FAIL** ("add to enum, decide scenarios");
   - `MISSING_IN_APP: <options>`: an enum value is gone or renamed -> **FAIL**;
   - optional `ORDER` difference as a warning row.
   Wire it into the blank-form capture (`Capture blank-form UI state`) and `tabFill` through the form's `SubLedgerUiSpec.FieldSpec` (declare the contract enum on the field), so every run that opens the form checks its fixed lists. The row is soft and parked in `UiFailureCollector`, then surfaced by `finalizeAsserts`: the test turns red on drift.
2. **Accepted drift.** If the change is a known application defect or an intentional gap, add a `UiKnownIssue` (matches component + property + exact actual value): the row shows amber KNOWN_ISSUE, never green, and the report prints "known issue now resolved" once the list matches again.
3. **A dedicated "option sets" smoke (proposed profile, fast, per environment, scheduled nightly).** Opens each registered form once and runs **only** the option-set checks, so lists that no data scenario touches are still covered. Replace the existing precedent `AccountClassLifecycle.verifyClassTypeDropdownFixedValues` (local list; `assertSameOptions` compares only the size and uses `contains`, as a hard assert that does not name the extra or missing option) with the shared helper.
4. **Registry + unit test (proposed).** A marker interface/registry for contract enums and a reflection test: every contract enum is registered, labels unique, round trip works. A new dropdown cannot then skip the contract.
5. **Notification channels.**
   - (a) **Report:** the FAIL row, the validation summary card and `ReportLogger.warn` (exists).
   - (b) **Jenkins JUnit trend:** the failing test shows as unstable (`testFailureIgnore=true`, so the build is UNSTABLE, not FAILED) (exists).
   - (c) **Machine-readable output (proposed):** `reports/runs/<runId>/option-drift.json` listing `{form, combo, newInApp, missingInApp, env}` for tools to read.
   - (d) **Push notification (proposed, not added):** a Jenkins `post { unstable / failure }` step (`emailext` or Slack). The Jenkinsfile has none today (`post.always` only does `junit`, `archiveArtifacts`, `publishHTML`); it needs an owner decision and credentials.
6. **Response workflow when notified.**
   | Signal | Action |
   |---|---|
   | `NEW_IN_APP` | add the constant (exact label, `dbCode` if any); decide which scenarios use it (add or consciously skip); update Excel enum keys; rerun the option-set smoke |
   | `MISSING_IN_APP` / rename | update the label; grep usages (`pages/**`, `flow/**`, Excel, fixtures); rerun the affected scenarios only |
   | `DEFAULT_CHANGED` / `NO_DEFAULT_IN_ENUM` / `DEFAULT_MISSING_IN_APP` (blank-form default differs from the enum) | confirm with the application owner whether the default really changed; update the enum default and the expected DB code; rerun the "defaults saved" scenario and the option-set check |
   | `UNKNOWN_DB_CODE` (saved code not in the enum) | the application now stores a new short code: read the schema/lookup, add the constant with its `dbCode`, rerun the DB validation |
   | not a defect but accepted | add a `UiKnownIssue` with the defect id |

## 5. Catalogue: fixed lists seen on the Vendor screens
Only values visible in the provided screenshots are listed; the remaining options of each list are `TODO(verify)` against the live application.
| Screen / field | Known values | Status |
|---|---|---|
| Procurement > Price Settings > Markdown on Item | the six above | all six seen |
| Procurement > Price Settings > Populate Item Basic Price | `As per below definition` | other options `TODO(verify)` |
| Procurement > Item Settings > rounding mode (RSP and WSP rows) | `Upper Round Off` | others `TODO(verify)` |
| Procurement > Price Settings > Round Off | `Upper Value` | others `TODO(verify)` |
| Procurement > Document Settings > Due Date Basis | `Entry Date` | others `TODO(verify)` |
| Production > Overdue Action | `No Restriction` | others `TODO(verify)` |
| Sales > Credit Verification > Credit Rule violation depends on | `None` | others `TODO(verify)` |
| Finance > TDS > Specify TDS Source | `COMPANY` | others `TODO(verify)` |
| Finance > Statutory > GST Category | `Unregistered` | may be master-driven `TODO(verify)` |
| Account Class > Class Type (existing test) | the list in `AccountClassLifecycle` | a precedent, currently a local `List` |
Master lookups on the same screens (not enums): Tax Region, Trade Group, Purchase Term, Purchase Form, Sales Term, Price List Name, ledgers, agent, purchase order booking currency.

## 6. Current state in the repo (read 2026-11-26)
| Piece | Status |
|---|---|
| Option enums with label/`fromExcel` (`ItcEligibilityType`, `PaymentSelectionType`, ... in `com.gsl.enums`), converters in `com.gsl.converter`, `ExcelEnumValidator` | exist |
| UI-text enums (`AddAccountClassFieldLabel`, ...) | exist |
| A check that compares an enum with the live dropdown | **does not exist** |
| Only precedent: `AccountClassLifecycle.verifyClassTypeDropdownFixedValues` + `AddAccountClassPage.getClassTypeOptions()` (native read of `data-qtip`) | exists; local `List`, weak compare |
| Vendor Price/Item/Order/Payment settings (incl. Markdown on Item) | **not in the framework at all** (no DTO field, page method or enum); Vendor settings DTOs hold `String` fields (`VendorProcurementSettings`, `VendorSalesSettings` incl. `actionOnCreditLimitExceed`) |
| `UiKnownIssue(s)`, `UiValidationFailure`, `UiSoftAssertGuardTest` | exist |
| `Options` column in `UiStyleBaseline.xlsx` | proposed in `docs/modules/master/SUBLEDGER_UI_VALIDATION_PLAN.md`; the decision here: **enum, not workbook** |
| Email/Slack notification in Jenkins | none |

## 7. Anti-patterns
- A `String` field or a literal for a fixed dropdown value; a local `List` of expected options inside a test.
- Comparing only the size or using `contains` (hides renames and extras); a hard assert that stops at the first difference without naming extra and missing options.
- A `default` branch that maps an unknown option to something; silently skipping a value the enum does not know.
- Reading the options from the Ext store or setting the combo through `Ext.ComponentQuery` (native only, see PAGE_COMPONENT_OBJECT_GUIDE 4a).
- Adding a fixed combo without registering its enum for the contract check; adding an enum constant without checking it appears in the live list.
- Turning a master lookup into an enum.
- Hard-coding the default in a DTO, Excel row or page method (or "fixing" a blank value by selecting the default in the fill step): blank means untouched, and the default comes from the enum.
- Expecting the DB to hold nothing/null for an untouched dropdown, or the label instead of the short code.

## 8. Done when (new or changed fixed dropdown)
- [ ] The list is classified (fixed vs master lookup) in the plan.
- [ ] One enum exists with exact labels in the application's order **and the DB short code** (`dbCode()`, `fromDbCode()` non-throwing); `fromExcel`/`fromLabel` throws with the allowed list; unit test written (labels and codes unique).
- [ ] The enum marks the UI default (at most one); the blank form's selected value is compared with it; a "defaults saved" scenario (field untouched, expected = default) and a non-default scenario exist; the untouched field is read back before Save and the DB validation asserts the default's code.
- [ ] DB validation asserts the saved short code equals `expected.dbCode()` and shows label + code (names in brackets); an unknown saved code is reported (`UNKNOWN_DB_CODE`).
- [ ] DTO, Excel and page method use the enum; the combo is entered natively with read-back.
- [ ] The enum is declared as the contract of the field in the UI spec and registered; the option-set check ran (or the report says it was not run live).
- [ ] The response workflow (section 4.6) is understood by whoever owns the form; drift appears in the report as `NEW_IN_APP` / `MISSING_IN_APP` rows.

## Source of Truth
`com.gsl.enums.ItcEligibilityType`, `PaymentSelectionType`, `com.gsl.converter.*`, `com.gsl.validation.ExcelEnumValidator`, `AccountClassLifecycle`, `AddAccountClassPage`, `com.gsl.validation.ui.{UiComponentValidator,UiKnownIssue,UiValidationFailure}`, `com.gsl.validation.ui.master.SubLedgerUiSpec`, `Jenkinsfile`, `docs/ui/ENUM_AND_LABEL_STANDARDS.md`, `docs/modules/master/SUBLEDGER_UI_VALIDATION_PLAN.md`, screenshot of Vendor > Procurement (2026-11-26).

## Status
Partially Verified: the current-state table was read from the code; `validateOptionSet`, `VendorMarkdownOnItem`, the registry, the option-sets profile, the drift file and the notification step are **proposed**. Nothing was run.

## Last Reviewed
2026-11-26

## Known Gaps
Full option lists (other than the six Markdown values) are unverified; whether each combo is paged; whether GST Category and similar are fixed or master-driven; the `dbCode`s (if any); who owns the Jenkins notification channel.
