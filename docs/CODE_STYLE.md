# CODE_STYLE

Canonical entry for how code is written in this repo. Detail lives in `docs/conventions/*`; this file states the rules and where the gaps are. Package base: `com.gsl` (framework, `src/main`) and `com.tests` (tests, `src/test`).

## 1. Language and libraries
- Java 17 (`maven.compiler.source/target=17`), Maven, **TestNG (not JUnit)**, Lombok 1.18.34 as annotation processor. Versions: `pom.xml` is the source of truth.
- Features in use *(exploration 2026-11-25, main sources)*: `@Builder` in 249 files, `@Data` 163, `@Getter` 159, records ~99, arrow-`case` switch expressions ~104, `var` 54, `instanceof` patterns 30, text blocks 13. Prefer records/switch expressions for new value types and branching; use Lombok `@Builder` for DTOs.
- Tests are TestNG with `@DataProvider`/`@DataSupplier`; assertions with AssertJ `SoftAssertions` or TestNG `Assert` ([TESTING](TESTING.md)).

## 2. Naming and structure ([naming-conventions](conventions/naming-conventions.md))
- Test classes `Create|Edit|Delete|Revert<Entity>`, `<Entity>UiValidation`, `<Entity>ApiTest`; `@TestCaseId` = `<MOD>-<ENTITY>-<OP>[-VARIANT]` (MOD `FIN`, `PRC`, `SLS`); suites `testng-<module>-<scope>.xml`; profiles kebab-case.
- Scenario layer: `<Entity>[Edit]ScenarioType`, `*TemplateLoader`, `*PredicateFactory`, `*FixtureFactory` (with `SHOULD_RUN`), `*DataSource`, `Merged*DataSupplier`, `Merged<Module><Entity>Data`. DAOs `Fin<Table>Dao`; validators `<Entity>DbValidator`; label enums `...Label`.
- Known inconsistencies: package casing (`Finance` vs `finance`, `Product_Definition`), `Ap`/`AP` casing, duplicate simple class names, `Merged*Data` package drift. Do not copy them; keep existing names stable unless renaming deliberately.
- Layering: generic mechanics (Excel I/O, Selenium actions) take only primitives/collections/functional interfaces and import no domain packages; domain rules live near the domain ([utility-layering](conventions/utility-layering.md)). Do not duplicate: reuse the shared bases ([no-duplication](conventions/no-duplication.md)); `mvn -Pcpd verify` writes a PMD copy/paste report (report-only).

## 3. Comments, Javadoc, imports
- Comment tags (`// !`, `// ?`, `// TODO:`, `// *`, `// //`): [comment-tags](conventions/comment-tags.md).
- Javadoc with `{@code}`/`{@link}`; many existing comments are long forensic notes tagged with run ids. New code: state the *why* and the evidence briefly; do not paste run logs.
- Imports: no inline fully-qualified names, avoid wildcard imports (42 test files use them *(exploration)*), config through `FrameworkConfig`/Owner interfaces (never `System.getProperty` for framework settings).

## 4. Logging
- `com.gsl.utils.Log` (SLF4J facade, `{}` placeholders) for framework logs; `com.gsl.reports.ReportLogger` with `LogCategory` for report-visible logs (`business`, `db`, `uiAction`, `validation`, ...). Log4j2 loggers: `MethodTrace`, `Business`, `UIActions`, `DBValidation`, `Diagnostics` ([LOGGING_AND_REPORTING](execution/LOGGING_AND_REPORTING.md)).
- Avoid `System.out.print*` (32 main files still use it *(exploration)*; `TestListener` redirects stdout to the logger). Never log secrets ([SECURITY](SECURITY.md)).

## 5. UI code rules
- **No private field-filling mechanics in page classes.** Use the central, parametrised controls (scope, label source, strategy, enum/string value); a new kind of filling is added to the central layer first; common fields (Owner Site, Cash/Bank, party picker) are application-wide ([ui/CENTRAL_FIELD_UTILITY_PLAN.md](ui/CENTRAL_FIELD_UTILITY_PLAN.md)). Seven `setCombo` copies in the sub-ledger layer and the Owner Site copies in voucher/GRC are the known duplicates (CPD target).
- No `PageFactory`/`@FindBy`; locators are `private static final By` (or `String.format` templates) in a nested `Loc` class, label-anchored with `normalize-space()`, scoped to the owning window, no numeric ExtJS ids, no absolute xpath, **no positional `[n]`** ([LOCATOR_STANDARDS](ui/LOCATOR_STANDARDS.md), [LOCATOR_CREATION_GUIDE](ui/LOCATOR_CREATION_GUIDE.md)).
- UI text in enums, not Excel or literals ([ENUM_AND_LABEL_STANDARDS](ui/ENUM_AND_LABEL_STANDARDS.md)).
- No `Thread.sleep` (61 legacy uses; do not add or copy); waits from `WaitConfig`; never raise a timeout to hide a flake.
- Tabbed forms: one class per level ([PAGE_COMPONENT_OBJECT_GUIDE](ui/PAGE_COMPONENT_OBJECT_GUIDE.md)).

### 5.1 Native UI interactions only (project rule)
Drive the UI like a user: **Selenium clicks, keys and Actions on DOM xpaths** through `SeleniumUtils`/`ActionUtils`/`WaitUtils`. JavaScript/ExtJS is allowed **only for passive observation** (`JavascriptExecutorUtils.waitForExtJS`, `waitForPageLoad`, reading mask/ajax/DOM state).
| Allowed (passive) | Not allowed (drives state) |
|---|---|
| `waitForExtJS()`, `waitForPageLoad()`, `Ext.Ajax.isLoading()`-style reads, reading `x-form-cb-checked` or `x-tab-active` from the DOM | `Ext.ComponentQuery` + `select/setValue/fireEvent`, `ExtJsUtils.setExtJsComboByLabel/ByName`, `ExtJsUtils.setGridCellValue`, `Ext.WindowManager`, `plugin.startEdit`, `rec.set`, `store.add`, JS focus/blur tricks |
Why: a real click/select fires the handlers a user triggers (e.g. TDS-applicability on a genuine combo `select`); injection bypasses them and can pass while the product is broken.
- **Tab movement** is a native click on the tab label span (`x-tab-inner`) inside the window container, then wait for the mask via DOM and **assert the tab is active** (`x-tab-active`) before filling; never activate a tab through JS.
- **Combos:** click/focus the input, clear, `sendKeys(value)`, wait for the visible `x-boundlist`, click the option by `td[@data-qtip='<value>']`, passive wait, **verify the field now shows the value**; a missing option fails loudly (no ENTER guess, no ExtJS fallback, no silent substitution).
- **Current violations (read 2026-11-25; migration is proposed, not done):** `ExtJsUtils.setExtJsComboByLabel`/`ComponentQuery` still appears in 15 files under `pages/**` and `flow/**`: 9 sub-ledger classes (`SubLedgerGeneralInformationPanel`, `SubLedgerClassPanel`, `SubLedgerBillingDetailsPanel`, `SubLedgerShippingDetailsPanel`, `SubLedgerProcurementTab`, `SubLedgerSalesTab`, `SubLedgerFinanceLedgersSubTab`, `SubLedgerFinanceStatutorySubTab`, `SubLedgerFinanceTdsSubTab`, each with ExtJS-first then native fallback in a `catch`), plus `APVoucherSubLedgerInformation`, `GeneralVoucherExpenseIncomeDetail` and four `Item*` components. `SubLedgerFooterBase.clickSave` uses a JS `blur()`. Tab clicks themselves are already native.
- **Grep gate (proposed, not wired):** in `src/main/java/com/gsl/pages/**` and `src/main/java/com/gsl/flow/**`, the pattern `Ext\.ComponentQuery|setExtJsCombo|setGridCellValue|startEdit|WindowManager` must return no match outside an explicit, dated legacy allowlist; run it in review and as a unit test later.

## 6. Test-quality rules ([test-quality-guardrails](conventions/test-quality-guardrails.md), G1-G25)
Group A tests must be able to fail (G1-G6: PASS needs an assertion, no swallowed exceptions, negatives assert message and no side effect, verify the save outcome, compare with expected-from-data, mutation check before "done"); B data (G7-G10: every field consumed, one scenario one behaviour, source chosen by method, no invented defaults); C layering (G11-G15, G20-G25: SQL only in DAOs, generic classes know no domain, no try/catch to pick data shape, no dead code, no copy-paste, new DB columns are explicit decisions, evidence per item, exact messages, fail fast, unit tests can fail, no silent data substitution); D reporting (G16-G17); E style (G18-G19). No automated gate exists yet (ArchUnit/grep gates proposed for G12 and G14).

## 7. Data and report conventions
- **Fixed dropdown lists are enums with the short DB code:** one enum per fixed list (`label()` = exact on-screen text in the application's order, `dbCode()` = stored short value, non-throwing `fromDbCode()`, one constant marked as the UI default; blank data = control untouched, expected = default), never a `String` or a local `List` in a test; the live list is compared with the enum (`NEW_IN_APP` / `MISSING_IN_APP`) and the saved DB code is asserted equal to `dbCode()`; master/DB-driven lists are not enums ([DROPDOWN_OPTION_CONTRACT_GUIDE](ui/DROPDOWN_OPTION_CONTRACT_GUIDE.md)).
- All three data modes implemented, no fallback ([NEW_TEST_FROM_SCRATCH_GUIDE](ai/NEW_TEST_FROM_SCRATCH_GUIDE.md) Step 6c); values in Excel/config, no hard-coded paths or tolerances (`db.creation.tolerance`).
- Step names are a report contract; DB levels print banner, SQL block, table and a green summary box ([DATABASE_GUIDELINES](data/DATABASE_GUIDELINES.md) 8.1).

## 8. Tooling
No `.editorconfig`, Checkstyle or Spotless; the only static analysis is the `cpd` profile (PMD, `minimumTokens=100`, `failOnViolation=false`, tests excluded). Compile with `.\mvnw.cmd -q compile` (`mvn`/`JAVA_HOME` are not on PATH).

## Source of Truth
`pom.xml`, `docs/conventions/*`, `ExtJsUtils`, `JavascriptExecutorUtils`, the `pages/**` and `flow/**` packages (grep 2026-11-25), memory note on native UI over ExtJS, exploration report 2026-11-25 for counts.

## Status
Partially Verified: cited classes exist; the violation list came from a grep of `pages/**` and `flow/**` on 2026-11-25; feature counts are from the exploration report.

## Last Reviewed
2026-11-25

## Known Gaps
No formatter or lint gate; the native-UI grep gate and ArchUnit checks are proposals; `TODO(verify)`: body of `ExtJsUtils.queryInvalidFields` (read-only?), voucher JS openers (`openCellEditorViaClick`, `openFifoRefSiteComboEditor`) still present, Extent log-category colours not documented.
