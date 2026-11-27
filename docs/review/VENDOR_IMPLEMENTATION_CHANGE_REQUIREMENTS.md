# Vendor Create — Required Changes in the Implementation

Consolidated change list for the Vendor Master Create automation (`CreateVendor` and the shared SubLedger stack), derived from the review findings ([VENDOR_CREATE_REVIEW_FINDINGS.md](VENDOR_CREATE_REVIEW_FINDINGS.md), VR-01..VR-26, and the fifth-pass items VR-27..VR-37 listed in section "Fifth-pass findings" below) and the current guidelines: [CODE_STYLE](../CODE_STYLE.md) 5.1, [TESTING](../TESTING.md), [CENTRAL_FIELD_UTILITY_PLAN](../ui/CENTRAL_FIELD_UTILITY_PLAN.md), [DROPDOWN_OPTION_CONTRACT_GUIDE](../ui/DROPDOWN_OPTION_CONTRACT_GUIDE.md), [PAGE_COMPONENT_OBJECT_GUIDE](../ui/PAGE_COMPONENT_OBJECT_GUIDE.md), [test-quality-guardrails](../conventions/test-quality-guardrails.md) (G1-G25), [naming-conventions](../conventions/naming-conventions.md). Detailed design for VR-22..VR-26: [VR-22_to_VR-26_FIX_DETAILS.md](VR-22_to_VR-26_FIX_DETAILS.md).

Goal: the Vendor tests (a) can fail, (b) drive the UI natively and verify what they enter, (c) cover the business rules, (d) are reusable by the sibling masters only after they are proven, (e) are wired into CI.

Status: **requirements only; nothing here is implemented.** Evidence level: items marked *(agent read)* come from read-only exploration passes on 2026-11-25 and were not all re-opened line by line; items marked `TODO(verify)` need the live DOM/DB. Class and file names were read from the source on 2026-11-25.

How to use: one work package (WP) = one PR. After each WP re-run only the affected scenarios (`-Pvendor-create -Denv=clone-staging -Drunmode=local -Dvendor.scenario=<NAME>`), never a full run.

## 0. Order and dependencies
WP0 (decisions + facts) -> WP1 (central controls) -> WP2 (tabs, page components, locators) -> WP3 (data model, enums, defaults) -> WP4 (flow + negatives) -> WP5 (DB validation, snapshot, reports) -> WP6 (coverage + Excel) -> WP7 (API mode) -> WP8 (wiring, CI, repository) -> WP9 (sibling masters). WP7 and WP8 may run in parallel with WP1-WP6.

| WP | Title | Findings closed |
|---|---|---|
| WP0 | Decisions and facts first | prerequisite for all |
| WP1 | Central field controls | VR-22, VR-23 (part), VR-34 |
| WP2 | Tabs, page components, locators, window scope | VR-23, VR-25, VR-34, VR-07 (part), VR-10 stub |
| WP3 | Data model: enums, defaults, no invented values | VR-04, VR-19, VR-26 |
| WP4 | Flow and negatives | VR-01, VR-02, VR-07, VR-12, VR-13, VR-15, VR-17 |
| WP5 | DB validation, snapshot, reporting, UI validation, IDs | VR-03, VR-08, VR-30, VR-31, VR-32, VR-33 |
| WP6 | Coverage and Excel | VR-05, VR-27, VR-28, VR-36 |
| WP7 | API data mode | VR-24 |
| WP8 | Wiring, CI, repository hygiene | VR-29, VR-14 (suites) |
| WP9 | Sibling masters | VR-35 |

---

## WP0 — Decisions and facts first (no code)
1. **Authoritative control names.** Use [CENTRAL_FIELD_UTILITY_PLAN](../ui/CENTRAL_FIELD_UTILITY_PLAN.md): `Combo`, `FixedOption`, `LabeledFieldLocator`, package `com.gsl.utils.Selenium.field` (mechanics) and `pages/pagecomponent/Common/fields` (application-wide fields). The older `LabeledCombo` / `pages/pagecomponent/Common/controls` names in PAGE_COMPONENT_OBJECT_GUIDE section 4 and in VR-22_to_VR-26_FIX_DETAILS.md must be aligned to it (documentation task).
2. **Scope.** Vendor only now; sibling masters later (WP9). Decide whether "API data mode" means reference-data gathering through the API (recommended, per Step 6c of the new-test guide) or an API create test (a separate test class).
3. **Capture the live DOM** (locator-builder workflow, [LOCATOR_CREATION_GUIDE](../ui/LOCATOR_CREATION_GUIDE.md)): the element that carries `x-tab-active` for an active tab; vertical sub-tabs; bound-list items and `data-qtip`; error elements on invalid fields; which dropdowns are **preselected on the Add form** (not only on Edit); enabled/disabled state of each field; the TDS source value casing (`COMPANY` in the dropdown guide vs `Company` in `SubLedgerLiveDbRefs`).
4. **Capture the live schema** (read-only): which `finsl` columns exist (is `clstype` a `finsl` column or only `admcls.clstype`?), `aud2_finsl.slcode`, and the short code (`dbCode`) and column of every fixed dropdown.
5. **Requirement -> scenario traceability matrix** from the use-case md (SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN section 8, SUBLEDGER_UI_VALIDATION_PLAN, ERP_BUSINESS_RULES): every rule becomes a scenario or a recorded exclusion.

---

## WP1 — Central field controls (VR-22, part of VR-23, VR-34)
**Why:** nine sub-ledger classes call `ExtJsUtils.setExtJsComboByLabel` first and fall back to native typing with a `Keys.ENTER` guess; nothing reads the value back (CODE_STYLE 5.1 calls this a defect).

**Create** (package `com.gsl.utils.Selenium.field`): `LabeledFieldLocator`, `Combo` (+ `TypeAndPick` strategy), `TextField`, `Checkbox`, `Radio`, and the `FixedOption` interface (`label()`, `dbCode()`, default flag). Reuse `SeleniumUtils.fillAndVerifyCommit`, `clickBoundlistOptionAcrossPages`, `actAndConfirmStable`, `ExtJsUtils.setExtJsRadio`.

**Behaviour:**
- Native only: click/focus, clear, type, click the bound-list option by `td[@data-qtip='<value>']`, passive wait, **read back and assert**.
- A missing option throws with label, wanted option and the visible options; no ENTER guess, no ExtJS fallback, no blanket catch.
- The value is a parameter: an enum constant for a fixed list, a string for a master lookup; `null`/blank means "leave untouched".

**Convert (introduce with the first caller, G14):** start with `SubLedgerClassPanel` (7 calls), then `SubLedgerGeneralInformationPanel`, `SubLedgerProcurementTab`, `SubLedgerSalesTab`, `SubLedgerFinanceLedgersSubTab`, `SubLedgerFinanceStatutorySubTab`, `SubLedgerFinanceTdsSubTab`, and the City combo in `SubLedgerBillingDetailsPanel` and `SubLedgerShippingDetailsPanel` (27 `setCombo` call sites in 9 classes).

**Delete:** the 7 private `setCombo` copies, the 2 City variants, the 9 `Keys.ENTER` guesses; replace the 5 `setInput` copies with `TextField` (with read-back); scope the PAN Yes/No radios to the PAN group (unscoped in `SubLedgerFinanceStatutorySubTab` and `SubLedgerClassPanel`).

**Tests:** `LabeledFieldLocatorUnitTest` (escaping, scoping); a grep-gate test: `Ext\.ComponentQuery|setExtJsCombo|setGridCellValue|startEdit|WindowManager|Keys\.ENTER` has no match in `pagecomponent/Common/subledger/**`, `flow/master/**`, `fixture/master/**`.

**Done when:** no ExtJS combo call or ENTER guess remains in the Vendor path; a missing option fails naming the field; one live pass per tab with the action trail showing click, type, option click and read-back.

---

## WP2 — Tabs, page components, locators, window scope (VR-23, VR-25, VR-34, part of VR-07)
- **Tab selection:** `ExtJsTabs.select(scope, label)` (+ vertical sub-tab): native click, mask wait, **assert `x-tab-active`** (and optionally one signature field). Replace the six `switchToTab()` copies (General, Procurement, Sales, Finance, Production, Udf) and the sub-tab switchers (Finance Statutory/Ledgers/General Ledger/TDS, Billing, Shipping). Labels from enums `SubLedgerTab`, `FinanceSubTab`. Opening a tab becomes explicit (`detail.open(tab)`), not a click hidden in an accessor.
- **Layout per master:** `SubLedgerLayout` on `SubLedgerDomain` (only tabs/sections in the layout are built; an absent tab throws `IllegalStateException`); form-specific fields declared with `FormField.domains()`; the same layout feeds `SubLedgerUiSpec.tabs()` / `fieldsForTab()` (VR-31). Design: PAGE_COMPONENT_OBJECT_GUIDE section 5.
- **Split mixed classes while converting:** `SubLedgerClassPanel` -> common `ClassificationPanel` + per-master extras; `SubLedgerFinanceStatutorySubTab` -> `RegistrationNumbersPanel` + `BankDetailsPanel`; one shared `DocumentSettingsPanel` and one `LogisticsPanel` for Procurement and Sales. Sales/Production/UDF are built when their scenarios are added (WP6); no panel without a production caller.
- **Window scope:** replace the static union `SubLedgerFooterBase.WINDOW_CONTAINER` (matches any visible window whose header/text contains Vendor, Sub Ledger, Customer or Channel; a nested "Select Vendor" popup could match) with the per-domain `SubLedgerDomain.getWindowContainerXPath()` passed to every component; scope the `SubLedgerListPageBase` Add button and header to the list container *(agent read)*.
- **Locators:** remove union `|` xpaths (`SubLedgerBillingDetailsPanel`, `SubLedgerShippingDetailsPanel`, `SubLedgerFinanceTdsSubTab`), `input[1]`, `position()=2`, loose `contains(normalize-space(),'Ledger'|'Form')` (`SubLedgerClassPanel`, `SubLedgerProcurementTab`), the tab-unscoped "Trade Group" label (Procurement and Sales); the bound-list value interpolation must be escaped and exact (not `contains`); inline label strings move to enums ([ENUM_AND_LABEL_STANDARDS](../ui/ENUM_AND_LABEL_STANDARDS.md)); `SubLedgerHeaderPanel` hard-coded exclusion list out of the xpath.
- **Footer:** `SubLedgerFooterBase.clickSave` replaces the JavaScript `document.activeElement.blur()` with a native TAB or click-away (no `catch (Exception ignored)`); `clickClose` waits for the window to close or for the discard dialog.
- **Cleanup:** delete the stale duplicate `pagecomponent/Procurement/Setup/VendorListPage.java`.
- **Tests:** blank-form smoke from the layout (expected tabs exist, an absent tab fails loudly); reflection test "every DTO field is consumed by a section".

---

## WP3 — Data model: enums, defaults, no invented values (VR-04, VR-19, VR-26; G7, G10, G25)
- **Fixed dropdowns become enums** ([DROPDOWN_OPTION_CONTRACT_GUIDE](../ui/DROPDOWN_OPTION_CONTRACT_GUIDE.md)): exact label, `dbCode()`, at most one UI default. Candidates: TDS source, TDS section list (if fixed), Markdown on Item, round-off modes, Due Date Basis, Overdue Action, Credit Rule violation depends on, GST category if fixed. `fromExcel`/`fromLabel` throws with the allowed list; `fromDbCode` is non-throwing; unit test: labels and codes unique, at most one default.
- **DTO fields typed:** `VendorProcurementSettings`, `VendorSalesSettings`, `VendorFinanceSettings` hold `String` fields today (including `actionOnCreditLimitExceed`); fixed lists become enum fields. Blank means "untouched"; the expectation is computed as `value ?? enum.uiDefault()`.
- **`SubLedgerLiveDbRefs`:** remove every `@Builder.Default` literal for resolved masters (class, AR ledger, tax region, trade group, purchase term, city, purchase GL, site). Resolve the never-resolved ones (owner site/OU, GST category if master-driven) through a DAO or the API. Add `requireResolved()` that throws `IllegalStateException("Vendor reference not resolved: <field>")` so the test Skips with the missing master named. Test inputs (address, pincode, PAN, GSTIN, contact, mobile) move to named constants in `VendorTemplateLoader` or Excel; PAN/GSTIN come from a format-valid generator. Delete unused fields (`classCode`, `arApLedgerCode`, `purchaseGlCode`, `state`, after a grep confirms they are unused).
- **`POSITIVE_WITH_TDS_194Q`** resolves the section by name and Skips when the environment has none (no assumed "194Q").
- **`MergedProcurementVendorData`** getters stop defaulting missing data ("Others", "Unregistered").
- **Scenarios:** for each important dropdown add a "defaults saved" scenario (field untouched, expected = default, DB code asserted) and a non-default scenario. `POSITIVE_SHIPPING_COPY_BILLING` and `INLINE_EMAIL_FORMAT` get real fill steps (shipping copy, email entry) or are removed until real.

---

## WP4 — Flow and negatives (VR-01, VR-02, VR-07, VR-12, VR-13, VR-15, VR-17)
- **`SubLedgerNegativeValidation`:** capture the exact message for every constant from a live run; remove the fallback phrases (`"PAN"`, `"Email"`, `"Vendor ID"`, `"Duplicate"`, ...); assert one `contains` on the exact text (as `NegativeValidation` does); keep the "unreadable dialog fails" behaviour; make the enum domain-neutral so siblings supply their own constants.
- **`verifySaveResult`:** derive `slid` from the application (window closed plus list row/search, or a success message), not from the test data; the positive predicate returns the observed outcome; the discard prompt is accepted only in the negative flow (use the existing `isNegative` parameter or remove it).
- **Domain strategy:** replace `SubLedgerDomainFiller.forDomain`'s `if (VENDOR)` + `instanceof MergedProcurementVendorData` (a Vendor DTO imported into the generic `flow.master` package) with a registry of per-domain fillers kept in the domain package, reading `SubLedgerData` capabilities; remove `instanceof` and Vendor wording from `SubLedgerDbValidator` Level 3; `SubLedgerUiSpecRegistry` keeps throwing for an unregistered domain.
- **Hygiene:** remove the remaining `catch (Exception ignored)` (about 6: flow and predicate), inline fully-qualified names, the inline `Ext.ComponentQuery` dump in the positive predicate (use `ExtJsUtils.queryInvalidFields()` or a DOM read); seed the report holders without try/catch; read `vendor.scenario` once through config (today `System.getProperty` in `VendorFixtureFactory` and twice in `ExcelVendorDataSource`).
- **`CreateVendor`:** keep `AppFeature.AUDIT` only on the positive method; whether `UserCredential`/`@ApiFlow` parity with the voucher tests is needed is `TODO(verify)` (pooled-session default works for Vendor).

---

## WP5 — DB validation, snapshot, reporting, UI validation, IDs (VR-03, VR-08, VR-30..VR-33)
- **`SubLedgerDbValidator`:** assert expected-from-data for every field (GST category, `tds_app`, purchase ledger, TDS source/section, AR ledger -> `glcode`, trade group / purchase term / tax region names equal to the data) and `saved column == expected.dbCode()` for enum fields, with a `label (code)` display and an `UNKNOWN_DB_CODE` row. A missing `aud2_finsl` row is a failure when `finsl` is audit-active; an audit-query exception is not swallowed. Remove invented fallbacks ("SUPPLIER", "L (Liability)", "Trade Group N", "Term N", "Tax Region N"). `clsTypeMatch` comes from the domain, not a hard-coded "S". Move the raw `aud2_finsl` / `aud2_transaction` SQL to `Aud2SnapshotDao` or a DAO. Split the ~580-line class (orchestration / assertions / HTML builders).
- **`SubLedgerCreateChangeSets`:** the rule `mustChangeTo("clstype")` targets a column that probably lives on `admcls`, not `finsl` (`FinSlDao` joins `admcls` for it), so it may never fire (`TODO(verify)` against the live schema in WP0); use `clscode`. Add `cmpcode` / `tds_app` rules. `SubLedgerPersistenceMapFactory.build(domain)` must honour `domain`. (The snapshot title is already domain-driven; no change needed.)
- **Reports:** `SubLedgerActualResultsLogger` computes every status from holder flags (UI validation section, Level 2/3 rows, negative rejection row, `cp_category_code` row currently hard-coded PASS; `childTablesVerified` / `domainSettingsVerified` are set but never read) *(agent read)*; extract the roughly ten helpers copied from `ActualResultsLogger` (Tally, table/row builders, match helpers, `esc`, summary HTML) into one shared renderer ([no-duplication](../conventions/no-duplication.md)). `SubLedgerExtentDescriptionLogger` uses `scenarioType.isNegative()` instead of `tcId.contains("NEG")`, states the duplicate-ID expectation correctly (one existing row, not zero), drops the unvalidated `cptype` / `createdon` claims, and adds the snapshot/audit expectation. `TestListener.onTestSkipped` resets the master accumulator (`TODO(verify)`: partial read).
- **UI validation:** fill `VendorUiSpec.fieldsForTab()` from the layout; declare the contract enum per fixed field (option-set and default check); add a `SubLedger` sheet and Vendor rows to `UiStyleBaseline.xlsx` in every env copy (none exist today in the 11 env copies) or make the missing rows a visible SKIP with the observed value; the spec reuses the page-component locators instead of a second heuristic copy.
- **`SubLedgerIdGenerator`:** `{PREFIX}_{yyMMddHHmmss}_{rand 1000..9998}` has one-second resolution and 9000 random values, so concurrent threads/JVMs can collide; add a process/thread-unique component and a DB existence check, keep <= 25 characters, fix the Javadoc example.

---

## WP6 — Coverage and Excel (VR-05, VR-27, VR-28, VR-36)
- **Scenarios from the traceability matrix** (all currently absent *(agent read)*): contact / mobile mandatory negatives; billing city/state/pin rules; GSTIN vs GST state and GSTIN vs PAN consistency; the no-PAN rule; TDS sections other than 194Q; over-max length rejection (only the at-max side exists); Sales credit settings (DTO loaded, never entered); Production and UDF tabs; shipping copy and email as real scenarios.
- **Lifecycle:** Edit Vendor; Delete/inactivate Vendor (doubles as cleanup); "vendor usable downstream" (visible/selectable in an AP voucher). Today only Create exists.
- **`Vendor.xlsx`** (every env copy, one identical set): add negative and boundary rows, use `DYNAMIC` ids (today one positive row `PRC-VENDOR-ADD-01` with the fixed id `VND_AUTO_EXCEL_01`, which would hit a duplicate on a second run), add a scenario column mapped to `VendorScenarioType` (unmapped = failure, no `tcId.contains("NEG"/"BND"/"INL")` sniffing). Remove the legacy single-sheet fallback and the exception-as-control-flow loader and the duplicated filter block in `ExcelVendorDataSource`. Add `createVendorNegativeBoundary` rows to `MasterTestData.xlsx` per env. The five existing copies differ (two md5 groups) and feature-03..08 have no `Vendor.xlsx`: make them identical or document those envs as unsupported.
- **Cleanup/retention policy:** every positive create persists a vendor; document either a unique-prefix + periodic environment cleanup, or use the Delete test as cleanup; record it in the module doc.

---

## WP7 — API data mode (VR-24)
Rule: a new test must work in EXCEL, DB and API with no fallback ([TESTING](../TESTING.md) 4; new-test guide Step 6c).
- Implement `ApiVendorDataSource` as reference-data gathering through `PartyMasterWebApiClient` / `VendorApiClient`: `load` returns placeholders exactly like `DbVendorDataSource`; `loadFreshForScenario` resolves reference masters through the API, builds the same refs object, calls `scenarioType.loadData(refs)`, records the calls in the API Test Data Gathering node; a master without an endpoint or value -> `IllegalStateException` (Skip with the name). Follow [api-pojo-standard](../conventions/api-pojo-standard.md).
- Alternative (needs an owner decision): a dated exemption in the module doc and DECISION_LOG, keep the fail-fast, and exclude Vendor from API profiles so runs do not show two permanent skips.
- Tests: `ApiVendorDataSourceUnitTest` with a stubbed client; live `-Dtestdata.source=API` run.

---

## WP8 — Wiring, CI, repository hygiene (VR-29, VR-14)
- **Jenkins:** add `vendor-create` to `allowedProfiles()` in the `Jenkinsfile` (currently rejected) and to `docs/jenkins-profiles.md`.
- **Coverage:** add `CoverageCatalog` rows for Vendor and a `SubLedgerExecutionGroup` (MANDATORY / REGRESSION); neither exists.
- **Unit tests:** put `VendorRemediationUnitTest`, `SubLedgerArchitectureUnitTest` and the new unit tests in a unit suite/profile (today in no suite); remove or strengthen tests that cannot fail (guardrail G24: e.g. non-null-only asserts).
- **Registration:** confirm that `subModule = "Vendor"` resolves against `SubModuleResolver` (`TODO(verify)`).
- **Git:** nothing for Vendor Master Create is committed and the five env `Vendor.xlsx` files are untracked; commit Vendor/SubLedger work separately from unrelated changes (approval workflow, the `AnnotationMethodInterceptor` rewrite, API pool labelling). Commit only when the owner asks.

---

## WP9 — Sibling masters (VR-35; only if in scope)
Current state *(agent read)*: `CreateSubLedgerOther`, `CreateSubLedgerEmployee`, `CreateCustomer`, `CreateChannel` are still ~160-line copy-pasted bodies; their scenario enums do not define `isNegative()` / `getNegativeValidation()` (defaults false / null) while the shared negative predicate asserts a non-null contract, so every sibling NEG_* scenario should fail; their suppliers hard-code a DB source and ignore `testdata.source`; DB fallbacks to literals ("Other", "General Expenses", "Kolkata") are silent substitution; no run of any sibling test appears under `reports/runs`; only `VENDOR` has a `SubLedgerUiSpec`.
Required before claiming reuse (guardrail G28): migrate to a domain-typed `SubLedgerCreateTestSupport`; give every scenario enum its negative contract with exact messages; honour `testdata.source` (Excel / DB / API arm or fail fast); remove silent fallbacks; register each `SubLedgerUiSpec`; run each once live. Otherwise the docs must say "Vendor only verified".

---

## Verification (applies to every WP)
- Compile: `.\mvnw.cmd -q compile`; unit tests with `-Denv=clone-staging`.
- Smallest live runs per affected scenario: one positive, one negative, one boundary, and one scenario per tab touched.
- Mutation check (G6) per change: wrong expected message, existing id, missing dropdown option, broken tab label, missing master -> the test must FAIL at the right step.
- Report check: the action trail shows real click / type / read-back lines; Level 1-4 boxes and Actual Results are computed, not static; the UI Validation node is present.
- Grep gates green (WP1).
- Final: every scenario run once individually on clone-staging; Excel, DB and API data mode each once; `qaprod` behaviour (`db.available=no`) stated explicitly.

## Fifth-pass findings (VR-27..VR-37) — summary
These are the items the earlier passes did not cover; the details are in the WPs above. They are not yet written up with full where/problem/fix entries in the findings file.
| ID | Finding | WP |
|---|---|---|
| VR-27 | Coverage is create-only; planned rules and lifecycle missing | WP6 |
| VR-28 | Excel: one positive row, fixed id, per-env drift, missing envs | WP6 |
| VR-29 | Wiring: Jenkins allowlist, CoverageCatalog, unit tests in no suite, nothing committed | WP8 |
| VR-30 | Reports tick checks nobody made; copied helpers; wrong expected text | WP5 |
| VR-31 | UI validation hollow for masters; no baseline rows | WP5 |
| VR-32 | Snapshot `clstype` rule likely a no-op; Level 4 audit not failing | WP5 |
| VR-33 | ID generator collisions | WP5 |
| VR-34 | Shared-component locator and window-scope quality | WP2 |
| VR-35 | Sibling masters not migrated, negative contract missing, no run evidence | WP9 |
| VR-36 | Data pollution; no cleanup, Edit or Delete | WP6 |
| VR-37 | Test shape vs voucher tests (`UserCredential`, `@ApiFlow`); uncertain | WP4 |

## Source of Truth
`src/main/java/com/gsl/pages/pagecomponent/Common/subledger/**`, `flow/master/*`, `utils/dataprovider/fixture/master/*`, `utils/dataprovider/source/procurement/*`, `validation/db/master/SubLedgerDbValidator.java`, `validation/snapshot/master/*`, `validation/ui/master/*`, `reports/master/*`, `reports/SubLedgerExtentDescriptionLogger.java`, `src/test/java/com/tests/Procurement/Setup/*`, `src/test/resources/env/*/data/Procurement/Setup/Vendor.xlsx`, `Jenkinsfile`, `pom.xml`, plus the guideline docs listed at the top.

## Status
Requirements document derived from three review passes (2026-11-24 and 2026-11-25) and three read-only exploration agents. Nothing implemented. Items marked *(agent read)* were not re-verified line by line by the author of this file; items marked `TODO(verify)` need the live DOM, schema or a run.

## Last Reviewed
2026-11-25

## Known Gaps
Real `dbCode`s and columns for the Vendor Price/Item/Order/Payment settings (no such field exists in the framework); which dropdowns are preselected on Add; owner-site behaviour on other screens; effort estimates; whether `@ApiFlow` / `UserCredential` parity is needed; the contents of older run folders that reference Vendor (not opened).
