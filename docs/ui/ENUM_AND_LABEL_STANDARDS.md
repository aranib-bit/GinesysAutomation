# Enum and Label Standards

## Rule
**Hardcoded UI text lives in Java enums - not in Excel and not as scattered inline literals.** This covers button labels, field labels, menu items, column headers, popup titles, dropdown/option texts, **expected validation/error/information messages** and **fixed component values** (see the two sections below).

Why: if the application renames a label, one enum constant changes. Excel is edited by many people; keeping UI contracts out of it removes the risk of an accidental edit breaking locators. Excel holds **scenario data** (names, amounts, which scenario, counts), not the words the application renders.

## Existing enum families (verified)
| Enum / interface | Package | Used for |
|---|---|---|
| `CommonButton` (`label()`, `locator()`, `scopedLocator(container)`) | `com.gsl.pages.enums` | OK, Yes, No, Cancel, Proceed, Continue, Accept, Select, Add; uses `normalize-space()` |
| `PaymentInfoLabel` (`label()`) | `...pages.enums.Finance.Operations.Common` | Payment Mode:, Instrument No.:, Instrument Date:, Reference: on the payment popup |
| `VoucherDocumentFormLabel implements ExtJsUtils.RadioFieldLabel` | `...Finance.Operations.General` | Radio group headings (`On Account:`) |
| `XpathUtils.LabelEnum` + `FormSection` | `com.gsl.utils.Selenium` | Contract for label enums that resolve a display-field locator: `ItemInformationDetailsFormLabel`, `BatchDetailsFormLabel` |
| `IVoucherListColumn` family (`CommonVoucherListColumn`, `GeneralVoucherListColumn`, `APVoucherListColumn`, `ARVoucherListColumn`) | `...Finance.Operations.*` | Grid column headers; consumed by `GridColumnMenu` |
| `MainMenuType`, `OperationsMenuType`, `SetupMenuType`, `ISubModule`, `SubModuleResolver` | per module | Navigation |
| `AddAccountClassFieldLabel`, `AccountGroupContextMenu`, `AccountClassActionsMenu`, `SubLedgerGridButtonLabel`, `CommonVoucherActionsMenu`, `PaymentMethod`, `PaymentStatus`, `FinanceVoucherListPageHeader` | `com.gsl.pages.enums...` | Screen-specific labels/menus |
| `PopupType`, `PopupOutcome`, `DocumentPopup.ButtonText` | `com.gsl.enums`, `com.gsl.pages...` | Popup classification and context buttons |
| `NegativeValidation` (`expectedMessage()`), `NegativeValidationSteps` | `com.gsl.utils.dataprovider.fixture.finance` | **Exact expected validation/error message text** per negative scenario, shared by AP/AR/GV; asserted through `DocumentPopup.verifyErrorMessage(expected)` (contains match) |
| `SubLedgerNegativeValidation` | `com.gsl.utils.dataprovider.fixture.master` | Sub-ledger/Vendor negative messages: exact primary text via `expectedMessage()` (same shape as `NegativeValidation`) **but `matches()` still accepts loose fallback phrases** (`"PAN"`, `"Email"`, ...) and most primary texts are not yet observed live - remove the fallbacks after capturing exact texts (VR-17 in [VENDOR_CREATE_REVIEW_FINDINGS](../review/VENDOR_CREATE_REVIEW_FINDINGS.md)) |

## Where Excel legitimately feeds enums
Excel cells carry a **scenario name or option key**, mapped to an enum by a converter in `com.gsl.converter` or `*ScenarioType` enums. Examples: `AdjustmentType` (`SelectDocument`, `Reference Site wise FIFO set-off`), `PaymentSelectionType` (`com.gsl.enums`, converter `PaymentSelectionConverter`; value `Cheque`), scenario type names, tag/state flags. The enum owns the on-screen text; Excel owns the choice. This Excel-cell -> scenario-name mapping applies **only in Excel mode**; in DB mode there is no Excel row and the scenario enum constant (e.g. `ArVoucherScenarioType.SELECT_DOCUMENT`) is itself the test case (see [TEST_DATA_ARCHITECTURE](../data/TEST_DATA_ARCHITECTURE.md) section 2.1).

TODO(verify): Excel option texts such as `Reference Site wise FIFO set-off` and `PaymentSelectionType` values look like on-screen option text. Check which workbook columns (under `src/test/resources/env/<env>/data/Finance/*.xlsx` and DTOs in `com.gsl.testdata`) hold text that is also rendered by the UI, and map them through an enum so an Excel edit cannot change what the page clicks.

## Recipe: add a new label enum
1. Check the table above; extend an existing enum when the text belongs to the same screen/popup and the same lookup mechanism.
2. Create the enum next to its siblings: `com.gsl.pages.enums.<Module>.<Area>.<Screen><Thing>Label`.
3. Constants in `UPPER_SNAKE_CASE`, value = the **exact** rendered text including punctuation (`"Payment Mode:"`).
4. Expose it consistently: either `label()` (like `PaymentInfoLabel`) or implement a library interface (`ExtJsUtils.RadioFieldLabel#getFieldLabel`, `XpathUtils.LabelEnum#getLabelText/getSection`) so the shared helper can build the locator.
5. Build locators from the enum in the owning class's `Loc`: `"//span[normalize-space()='" + PaymentInfoLabel.PAYMENT_MODE.label() + "']"`.
6. Javadoc: which screen renders it, where it is consumed, and how it was verified.
7. Never duplicate a constant that exists in `CommonButton` or a popup's own `ButtonText`; the `CommonButton` Javadoc lists which buttons are owned elsewhere.

## Expected UI messages (validation, error, information text)
**The text the application shows after a failed or special action is a UI contract exactly like a label, so it lives in an enum - never in Excel, never inline in a test or predicate, and never as loose keywords.**

Voucher reference: `NegativeValidation` (`com.gsl.utils.dataprovider.fixture.finance`). One constant = one message string the UI renders (e.g. `BLANK_CASHBANK("Cash/Bank: This field is required.")`, `ZERO_AMOUNT_DIALOG("Some problems encountered in the detail section.")`); `expectedMessage()` returns it. The scenario enum points at its constant, the shared behaviour predicate asserts it through `DocumentPopup.verifyErrorMessage(expected)` (a `contains()` match, so a known dynamic prefix such as the "1." line number is simply left out of the constant), and shared steps in `NegativeValidationSteps` cover dialog + row-tooltip checks. No change is needed in the test class, data source or DB validator when a new negative scenario is added.

Rules for any new test (voucher, master, setup):
1. **One enum constant per distinct message, holding the exact rendered text.** Capture it from a live run or the app's resource strings - do not guess. A string you have not seen yet is marked `TODO(verify)` in its Javadoc and is not relied on in CI (see the `T-03` note in `NegativeValidation`).
2. **Assert the exact message, not keywords.** No "any of these words" matchers (`"ID"`, `"required"`, `"format"`): they match unrelated messages (`"id"` is inside "invalid"). Assert `contains(expectedMessage())` on the whole text, or `equals` when the message is static; fail if the message cannot be read.
3. **Scenario -> message is a field on the scenario enum** (`isNegative()` / `getNegativeValidation()`), set where the scenario is declared. Not derived from test-case ids, report text or Excel.
4. **Reuse before adding.** Search `NegativeValidation` first; a master screen that shows the same app text reuses the constant. New domains add a constant to an existing catalogue or a sibling enum with the same shape (`expectedMessage()`), never a different matching mechanism.
5. **Recipe for a new negative scenario:** add the constant (exact text) -> add a template method in the scenario's `*TemplateLoader` that sets the one invalid/blank field -> add the scenario enum constant pointing to template, behaviour predicate and message -> add it to the `*FixtureFactory.SHOULD_RUN` case for its test method. Details: [NEW_TEST_FROM_SCRATCH_GUIDE](../ai/NEW_TEST_FROM_SCRATCH_GUIDE.md) Step 6b.
6. **Message assertion + no-side-effect assertion go together** (popup text asserted, then DB/UI shows nothing persisted) - see [test-quality-guardrails](../conventions/test-quality-guardrails.md) G3 and G22.

## Fixed component values (presets, defaults, expected option lists)
Values the application itself supplies or constrains are also contracts and follow the same rule as labels:
- **Preset/default values a field shows on a blank form** (e.g. a default status, a default currency, a pre-selected radio): constants in the owning screen's enum or in `UiStyleBaseline.xlsx` when they are *style/state* expectations validated by the UI validation stage ([UI_VALIDATION_STANDARDS](UI_VALIDATION_STANDARDS.md)). Not in DTO defaults.
- **Expected dropdown/option lists and tab/section names** are enum constants next to the label enum for that screen (`<Entity><Purpose>Label`), and the UI spec for the screen reads them.
- **Fixed dropdown lists (e.g. Vendor > Price Settings > Markdown on Item) = one enum per list, mandatory.** The enum holds the exact on-screen option text in the application's order, is used by tests/DTOs/Excel/page methods (never a `String` or a local `List`), and is the **expected-option contract** compared with the live list on every run so that an added, removed or renamed option is reported (`NEW_IN_APP` / `MISSING_IN_APP`). The enum also carries the **short DB code** and marks the application's **UI default option** (pre-selected; saved when the test changes nothing: blank data = control untouched, expected = default). Master/DB-driven lists (trade group, purchase term, tax region, ledgers) are **not** enums. Full rule, enum shape, drift-notification plan and response workflow: [DROPDOWN_OPTION_CONTRACT_GUIDE](DROPDOWN_OPTION_CONTRACT_GUIDE.md).
- **Test-input values** (what the test types or selects: names, amounts, which scenario) are scenario data: Excel/DB/DTO. The line to hold: *does the application decide this value (enum) or does the test decide it (data)?*
- **No silent substitution:** a fill step must not replace a blank data value with a hard-coded default (a "Company" TDS source when the scenario wants it blank). Blank in data means blank on screen (finding VR-19).
TODO(verify): the repository has no single catalogue of preset/default component values today; the rules above are the intended convention, derived from the label-enum and `UiStyleBaseline` practice. Check the first screen that needs one and extend this section with the real class names.

## Do / Don't
- Do keep one source of truth per label; page-specific buttons stay in that page's `Loc`.
- Do add every expected validation/error/information message to an enum (exact text), whether or not more than one test asserts it - see "Expected UI messages".
- Don't match messages with keyword lists; don't derive the expected message from Excel or report text.
- Don't put label text in `*.properties`, Excel or test code.
- Don't build enums that only wrap a locator for one use (use `Loc`).

## Source of Truth
`CommonButton`, `PaymentInfoLabel`, `VoucherDocumentFormLabel`, `XpathUtils`, `ExtJsUtils.RadioFieldLabel`, `com.gsl.pages.enums.**`, `com.gsl.converter.*`.

## Status
Partially Verified (enum classes read; Excel column audit not done).

## Last Reviewed
2026-11-24

## Known Gaps
- Excel-column audit (see TODO above) not performed.
- Not every enum under `com.gsl.pages.enums` was opened; the table lists the ones that were.
