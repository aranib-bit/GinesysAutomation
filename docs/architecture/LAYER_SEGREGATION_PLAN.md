# Layer Segregation Plan (TestGrid 4-layer model) — SeleniumFramework3.141_NEW

> On approval this file is copied to `docs/architecture/LAYER_SEGREGATION_PLAN.md` (deliverable .md), and the draw.io diagram is produced at `docs/architecture/test-automation-layers.drawio` (no draw.io MCP is connected; a valid mxGraph XML file is written instead).

## 1. Context
TestGrid's model: Test Generation -> Test Definition -> Test Execution -> Test Adaptation (GUI/API/DB), plus test data, environment, reporting, CI/CD, traceability and AI extensions. This framework already has every layer except Generation/Traceability and AI. The weakness is not missing layers but **leaky boundaries** (verified by survey).

## 2. Current mapping (layer -> packages)
| Layer | Packages / classes |
|---|---|
| Generation | `src/test/resources/Finance/*.xlsx` scenario sheets, `docs/domain`, `docs/coverage`, coverage workbook. Gap: no requirement linkage |
| Definition | `testng*.xml` (47), pom profiles (42), `com.tests.*` (144), `@FrameworkAnnotation`, `AnnotationMethodInterceptor`, `com.gsl.flow` (`StepExecutor`, `VoucherSaveFlowSteps`), `Merged*DataSupplier`, scenario/fixture classes |
| Execution | `listeners`, `WebTest/WebApiTest`, `driver` (`SessionPool`, `SessionManager`), `concurrent`, `execution`, `remote`, `Jenkinsfile`, `docker/` |
| Adaptation | GUI: `pages`, `popup`, `extjs`, `utils/Selenium`. API: `api` (327). DB: `database` (DAOs, JDBI) |
| Cross-cutting | `validation`, `reports`, `diagnostics`, `config`, `enums`, `model`, `testdata`, `approval` |

## 3. Violations to fix (verified)
- ~30 tests import `com.gsl.database.*`; raw SQL in `CreateGroupTest`.
- Inline SQL outside DAOs: ~14 `Db*DataSource`, `SuiteDataLoader`, `SnapshotService`, DB validators, `VoucherReportUtils`.
- `driver/*` imports `pages.HomePage/LoginPage`; `database/*BackfillStrategy` imports `reports.*`; `JavascriptExecutorUtils` imports a pages enum; `flow/*` touches DB and Selenium utils; 2 pages touch DB (`AdjustmentEntry.java:415`).
- 43 files >500 lines (worst: `JavascriptExecutorUtils` 4754, `DbApVoucherDataSource` 1703, `GeneralVoucherExpenseIncomeDetail` 1608, `ActualResultsLogger` 1599).
- `utils` (227) is a catch-all; scenario/fixture/predicate classes live in `utils/dataprovider/fixture` though they are business rules.
- Repo-root clutter (~200 `index_*.html`, logs, stray `* - Copy.xlsx`), 61 `Thread.sleep`, 27 empty catches, placeholder `Dockerfile`, unit tests not in any suite.

## 4. Where fixture factories / BiPredicate belong
`*FixtureFactory`, `*PredicateFactory`, `*ScenarioType` (`utils/dataprovider/fixture/**`): a `BiPredicate<ScenarioType,String>` (`SHOULD_RUN`) decides which scenarios run for a test method. That is **Test Definition / business rule**, not a generic util. Target: `com.gsl.testdata.scenario.<domain>`. `api/fixture/*ApiFixtureFactory` stay in the adaptation layer (API fixtures). `ValidationRule` and `ApprovalOperator` predicates move beside `validation` / `approval.evaluator`.

## 5. Phased plan (each phase = separate behaviour-preserving PR; compile + affected-scenario re-run only)
- **Phase 0 – Safety net (no moves):** ArchUnit tests with a frozen baseline (`src/test/java/com/architecture/LayerRulesTest`); rules: tests !-> database/selenium; pages !-> database; driver/database/api !-> pages/reports; SQL only in `database.dao`. Add `unit` Maven profile + suite listing the ~60 `*UnitTest` classes. Clean root clutter and extend `.gitignore` (confirm deletions with user first).
- **Phase 1 – Cheap wins:** move the 2 page DB calls and ~30 test DB calls behind flow/validation helpers; delete raw SQL in `CreateGroupTest`; replace empty catches with diagnostics; remove stray `* - Copy.xlsx`.
- **Phase 2 – Dependency inversion:** `driver` -> small `LoginAction`/`HomeNav` interface implemented by pages; `database` backfill strategies emit events/`StepLogger` interface instead of importing `reports`.
- **Phase 3 – SQL to DAOs:** extract inline SQL from `Db*DataSource`, `SnapshotService`, validators, `SuiteDataLoader` into `database/dao`.
- **Phase 4 – Relocate scenario logic:** move `utils/dataprovider/fixture/**` rules to `testdata.scenario`; keep suppliers thin; update imports (IDE refactor).
- **Phase 5 – Split giants:** `JavascriptExecutorUtils`, `GridColumnMenu`, `GeneralVoucherExpenseIncomeDetail`, `ActualResultsLogger`, `DbApVoucherDataSource`, template loaders; one class per responsibility, no logic change.
- **Phase 6a – Keyword layer (see 5a, K1–K12):** `VoucherAddPage` interface + `VoucherCreateFlowSteps`, `MasterSaveFlowSteps`, login/navigate steps, generated step catalogue, optional scenario-sheet `Steps` column.
- **Phase 6 – Generation/traceability/CI:** `@FrameworkAnnotation(requirementId, jiraKey)` surfaced in coverage workbook + Extent; Jenkins quality gate (pass-rate/smoke) despite `testFailureIgnore=true`; scenario-sheet -> test scaffold script.
- **Phase 7 (optional) – AI:** diagnostics-only self-healing locator fallback (logged, never masks failures); history-based test prioritisation.

## 5a. Framework rating and keyword-layer gaps (added)
**Rating: Hybrid, code-centric (data-driven ~9/10, keyword ~4/10).** `FixtureFactory` + `BiPredicate` + scenario enum = data-variant routing (data-driven), NOT keywords (they name data cases, not actions; no interpreter). The only keyword-like assets are `com.gsl.flow` steps + `StepExecutor.step(...)`, called from Java.

### What exists (survey-verified)
- Shared flow steps: `VoucherSaveFlowSteps` (save, post-save dialogs, verify, close, DB validation, soft steps, finalize), `VoucherEditFlowSteps`, `AdjustmentFlowSteps`/`DocumentAdjustmentFlow`, `PostSaveDialogHandler.forDomain`, `TdsApplicableAmountFlow` (AP only), `TdsAutoReleaseFlow` (AR only), `SubLedgerSaveFlowSteps` (+`fillHeader`, sub-ledger only).
- Only 10 test classes use `*FlowSteps` (voucher create/edit/delete/revert/API tests). Per-page fluent methods (`fillDocumentHeader`, `fillExpenseIncomeRows`, `selectPaymentMode`, `clickSave`, ...) exist but are not registered as named steps.

### Missing keyword steps (to add to Phase 6)
| # | Area | Missing | Today |
|---|---|---|---|
| K1 | Voucher (AR/AP/GV) | `openVoucher(domain)` (navigate + Add) | inline in each test via NavigationUtils |
| K2 | Voucher | `enterHeader(domain, DocumentInformation)` | 3 same-named page methods (`ApVoucherAdd/ArVoucherAdd/GeneralVoucherAdd.fillDocumentHeader`), no shared interface |
| K3 | Voucher | `fillRows`, `fillPayment`, `fillTdsAndNetPayable`, `selectDocument/adjust` as unified steps | per-domain page methods; AP vs GV differ |
| K4 | Voucher | `revertVoucher` step (only `RevertApVoucher` uses flow steps; `RevertGeneralVoucher` doesn't), `deleteVoucher` step for GV | logic inside test classes |
| K5 | Voucher | `VoucherAddPage` interface implemented by the 3 Add pages; `VoucherCreateFlowSteps` dispatching on `VoucherDomain` | none |
| K6 | Masters (no flow steps at all) | `CreateAccountGroup`, `AccountGroupLifecycle`, `AccountClassLifecycle`, `CreateVendor`, `CreateItem`, `CreateGroup`, `CreateCategory` have 0 `StepExecutor`/FlowSteps usage | logic in test bodies |
| K7 | Masters (partial) | Sub-ledger/Customer/Channel use `SubLedgerSaveFlowSteps`; Vendor/Item/Group/Category/AccountGroup/AccountClass need an equivalent `MasterSaveFlowSteps` (open, fill, save, verify, DB check) | only sub-ledger has it |
| K8 | Procurement / Inventory ops | `Receipts`, `MergedReceiptTest`, `ReceiptsDataTest`, DC/GRC WMS verification: no flow layer, no StepExecutor | legacy/commented code |
| K9 | Cross-cutting | `login(user)`, `navigateToModule(menu)`, `logout` as named steps (today `SessionManager` + `NavigationUtils` direct calls) | direct calls |
| K10 | Cross-cutting | List-view verification, UI validation, snapshot validation as named steps (`ListViewVerification` 911 lines, `*UiValidation`) | test-owned logic |
| K11 | Infra | Step catalogue (generated doc of all keywords + params), and optional scenario-sheet column `Steps` (ordered keyword names) + small interpreter mapping names -> flow methods; keep optional for ExtJS-timing-sensitive flows | none |
| K12 | Report | Every keyword wrapped in `StepExecutor.step(name, ...)` so Extent shows the keyword name | partial |

Principle: only unify steps that are identical across domains; keep AP-specific (advance/TDS) as domain flows. Order: K5 -> K1/K2 -> K3 -> K4 -> K9 -> K6/K7 -> K8/K10 -> K11/K12.

## 6. Pros and cons
**Pros:** regressions blocked by ArchUnit; UI/API/DB changes localised to one layer; DB layer reusable without reporting (enables DB-less/API modes); smaller files = easier review/fewer conflicts; scenario rules discoverable; docs, graphify and agents match packages; fast unit tier on every commit.
**Cons:** big mechanical churn (1632 main files) breaking imports, TestNG XML refs, `-Dtest` names, docs; E2E verification is slow and needs live ERP/DB (DB envs were down); conflicts with many in-flight modified files; some couplings are deliberate (pages -> `validation.ui`, flows -> Extent step tree) so purity adds interfaces/indirection; ArchUnit baseline needs upkeep; splitting `JavascriptExecutorUtils` risks ExtJS timing changes.
**Mitigation:** baseline-first, small PRs, IDE-driven moves, re-run only affected scenarios (no full suite), keep current behaviour.

## 7. Diagram (after approval)
Write `docs/architecture/test-automation-layers.drawio`: top lane CI/CD; four swimlanes (Generation, Definition, Execution, Adaptation) each listing real packages from section 2; side lanes Test Data, Environment/Config, Validation, Reporting/Diagnostics; flow arrows Scenarios -> Suites/Tests(+suppliers, scenario rules) -> Execution (listeners, SessionPool, Grid) -> Adapters (pages / API clients / DAOs) -> ERP + DB; dashed gap boxes for traceability and AI.

## 7a. Conditional-field rules (Vendor: Allow Cash Discount, Logistics Applicable) — generic design
Finding: today only the parent checkboxes exist. `DocumentSettingsPanel.setAllowCashDiscount` and `IncomingLogisticsPanel.setLogisticsApplicable/setEnableBaleWiseQty` just tick boxes; `VendorProcurementSettings` has no Discount % / Allowed Days fields; `VendorTemplateLoader` hard-codes `allowCashDiscount(false)` and `logisticsApplicable(true)/enableBaleWiseQty(false)`; `SubLedgerNegativeValidation` has no cash-discount entries; `VendorScenarioType` has no scenario for either rule. (Discount % / Allowed Days locators and the exact error text must be captured live first — locator-builder agent.)

Generic model: a **DependentFieldRule** = parent toggle + child fields + child mode (MANDATORY | OPTIONAL | HIDDEN-when-off). Data-defined once, consumed by every layer.
- Enum/spec (`com.gsl.testdata.scenario.master`, per Phase 4): `DependentFieldRule { PARENT_LABEL, List<Child(label, MANDATORY|OPTIONAL)> }`. Instances: CASH_DISCOUNT(parent ALLOW_CASH_DISCOUNT; children DISCOUNT_PCT=MANDATORY, ALLOWED_DAYS=MANDATORY); LOGISTICS(parent LOGISTICS_APPLICABLE; child ENABLE_BALE_WISE_QTY=OPTIONAL). Labels go in `SubLedgerFieldLabel` (add DISCOUNT_PCT, ALLOWED_DAYS) — no hard-coded strings.
- Page component (adaptation): `DocumentSettingsPanel` gains `setCashDiscount(boolean allow, String pct, String days)`; `IncomingLogisticsPanel` keeps `setEnableBaleWiseQty`. Add ONE generic `DependentFieldPanel`/helper using `Checkbox.set`, `isChildEnabled(label)`, `setChild(label,value)` so both reuse it. No `[1]` xpath indexes; use `LabeledFieldLocator`.
- Test data: add `cashDiscountPct`, `cashDiscountAllowedDays` columns to `VendorProcurementSettings` (+ Excel); `VendorTemplateLoader` builds variants from rule, not literals.
- Scenarios (`VendorScenarioType`, reuse `negativeFormValidationBehavior()`):
  - Positive: POS_CASHDISC_ON_WITH_PCT_DAYS; POS_CASHDISC_OFF (children hidden/ignored); POS_LOGISTICS_ON_BALE_ON; POS_LOGISTICS_ON_BALE_OFF (optional proves non-mandatory); POS_LOGISTICS_OFF.
  - Negative: NEG_CASHDISC_NO_PCT; NEG_CASHDISC_NO_DAYS; NEG_CASHDISC_NO_PCT_NO_DAYS. Boundary: pct 0/101/non-numeric, days 0/negative (only if the app rejects — verify live).
  - Logistics has NO negative (bale-wise optional) — assert save succeeds with it blank/off, and that Bale-wise is disabled/hidden when Logistics is off (UI state check).
- Expected messages: add `NEG_CASHDISC_PCT_REQUIRED`, `NEG_CASHDISC_DAYS_REQUIRED` to `SubLedgerNegativeValidation` (text captured live, VR-17 style).
- Flow: `SubLedgerDomainFiller` iterates the rule: set parent, then for each child set value unless the scenario blanks it (scenario carries `blankChild`).
- **New test case** `com.tests.Procurement.Setup.CreateVendorConditionalFields` (separate class, not edit of `CreateVendor`; wire via the `test-wiring` agent following `CreateVendor`/`SubLedgerCreateTestSupport`): one `@Test` + `@DataProvider` (new `MergedVendorConditionalDataSupplier` built on `VendorFixtureFactory` with a `SHOULD_RUN` BiPredicate for the new scenarios) — positive path saves + DB check; negative path asserts save blocked and error matches enum. Add a new `testng-vendor-conditional.xml` suite + Maven profile `vendor-conditional`, and the `@FrameworkAnnotation` tags used by sibling vendor tests. No new method per rule.
- DB validation: `SubLedgerDbValidator` add asserts for cash-discount flag/pct/days and bale-wise columns (column names from DB via live check) and for negative: no `finsl` row created.
- Unit tests: rule-spec test (pure Java) asserting each rule's children/mode, run in the `unit` profile; no live ERP needed.
- Reuse for other masters (Customer, Channel) by adding rule instances only.

## 8. Verification
- `mvnw.cmd -Denv=clone-staging -Dtest=LayerRulesTest test` (IntelliJ-bundled Maven, JDK 17); baseline count must only decrease.
- `mvnw compile` per phase; unit profile green; re-run only affected scenarios.
- Open `.drawio` in draw.io; every box names an existing package.
