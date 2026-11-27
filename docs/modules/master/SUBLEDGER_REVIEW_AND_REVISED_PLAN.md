# Sub-Ledger Masters — Review & Revised Plan

> **Status update 2026-11-24 (added by the AI-docs pass; original text below left intact):** the `SubLedgerActualResultsLogger`/master `DomainReporter`, master audit (`aud2_finsl` Level 4, `SubLedgerPersistenceMapFactory`, `SubLedgerCreateChangeSets`), UI spec/stage/registry and the other four masters' tests now exist on disk (not run live), and the `setUiOwnerSite("1")` placeholder cited below is gone. Still true/open: the validator prints flat per-level lines with **no per-level summary box or data table**, Level 3 is existence-only, pass lines are logged before assertions, and the Actual Results Level 2/3 rows are hard-coded PASS. Details and proposed fixes: [DATABASE_GUIDELINES 8.1c](../../data/DATABASE_GUIDELINES.md). Line numbers cited below may be stale.

Review of [SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md](SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md) (Vendor, Customer, Sub Ledger Other, Sub Ledger Employee, Channel — all `finsl`) against the current framework, including the scenario-enum + BiPredicate flow, the DB validation layer and the Extent/`StepExecutor` report structure.

Status: **review + plan only. No code has been changed by this review.** Items marked `TODO(verify)` could not be confirmed (DB MCP was unavailable; no live UI run). Updated 2026-11-20 against the working tree: the Phase 2 Vendor classes are present on disk, uncommitted, not yet reviewed (another process was still editing them); none has been run live.

---

> **Code-level review (2026-11-24):** the Vendor/SubLedger classes were reviewed line by line; 14 findings with fixes are in [../../review/VENDOR_CREATE_REVIEW_FINDINGS.md](../../review/VENDOR_CREATE_REVIEW_FINDINGS.md). Preventive rules: [../../conventions/test-quality-guardrails.md](../../conventions/test-quality-guardrails.md).

## 1. Context

The page layer from the original plan is largely built: every class in its Section 11 exists on disk. Vendor already has `CreateVendor` (two methods since 2026-11-20: `createVendor` / `PRC-VENDOR-ADD-POS` and `createVendorNegativeBoundary` / `PRC-VENDOR-ADD-NEG`), `MergedProcVendorDataSupplier` (routes EXCEL/DB/API), Excel/Db/Api vendor data sources, `testng-vendor.xml` and the `vendor-create` pom profile; `VendorSaveFlowSteps` and `VendorDbValidator` still exist but `CreateVendor` no longer calls them. Sales & Distribution navigation also exists (`SalesDistribution.Setup.SetupMenuType` with `CUSTOMER`/`CHANNEL`, `NavigationUtils.navigateToSalesDistributionSetupSideMenu`).

Two problems:
1. The doc is written in the Excel-supplier style. The framework's current way to add a test case (GV/AP/AR) is a **scenario enum + BiPredicate**.
2. Several statements in the doc do not match the code (Section 3).

---

## 2. Review findings — architectural gaps

| # | Gap | Detail |
|---|---|---|
| 1 | No scenario enum / BiPredicate layer | Vouchers use `VoucherScenarioType<D,P,R>` with two BiPredicate layers (Section 4.2). At review time Vendor had none; `SubLedgerScenarioType`, `VendorScenarioType`, `SubLedgerPredicateFactory` and `VendorFixtureFactory` are now present on disk, uncommitted, not yet reviewed. |
| 2 | `SubLedgerData` is not generic | **Done (2026-11-20).** It was importing `Vendor*` types and declaring `getExistingVendorId()`; it is now clean (17 getters, no `Vendor*` import; untracked file, re-check before relying on it). |
| 3 | Per-domain DTOs and shared flow missing | `MergedCustomerData`, `MergedSubLedgerOtherData`, `MergedSubLedgerEmployeeData` and `MergedChannelData` still do not exist (Planned). `SubLedgerSaveFlowSteps` / `SubLedgerSaveCtx` (`flow/master`) are now present on disk, uncommitted, not yet reviewed; they duplicate `softStep`/`finalizeAsserts` from `VoucherSaveFlowSteps` (see `docs/conventions/no-duplication.md`). |
| 4 | No selection / claim story | Vouchers use `DocumentSelector`, `DataAvailabilityGuard`, `DataClaims`, `SkipException` on data shortage. Sub-ledger creation needs unique-ID claims and prerequisite-master selection with backfill. As of 2026-11-20 `DbVendorDataSource` / `SubLedgerLazyLoader` use none of `DataClaims`, `DataAvailabilityGuard` or backfill (still Planned); `CreateVendor` only converts a lazy-load exception into a `SkipException`. |
| 5 | No coverage catalogue / execution groups | No `CoverageCatalog` rows or `*ExecutionGroup` tier (MANDATORY / REGRESSION) for sub-ledgers. Still true: Vendor has no `CoverageCatalog` row and `SubLedgerExecutionGroup` does not exist. |
| 6 | Run mode vs data source risk | `testdata.source` (Excel/DB/API) is only how data is gathered; keep it separate from run mode and from validation switches. |
| 7 | Legacy duplicates | Untracked old `Vendor*Tab`, `VendorFooter`, `vendor/` folder and a second `VendorListPage` under `pagecomponent/Procurement/Setup`. Decide delete vs keep. |
| 8 | DB validation layer essentially missing | At review time `VendorDbValidator` was a 54-line existence check (Section 4.4); `SubLedgerDbValidator` / `SubLedgerDbContext` are now present on disk, uncommitted, not yet reviewed (Level 2/3 only log, see 3.2). |
| 9 | Extent report structure unspecified | Vendor's report was flat (Section 4.5); `CreateVendor` now uses `StepExecutor` steps, `DbGatheringExtentLogger` and `SubLedgerExtentDescriptionLogger` (present on disk, uncommitted, not yet reviewed, not run live). |

---

## 3. Review findings — factual errors in the original doc

| Doc says | What the code shows |
|---|---|
| ID format `{PREFIX}_{TS}_{RAND4}`; `UniqueNameGenerator` resolves `DYNAMIC` | `UniqueNameGenerator` (`api/core`) only has item/batch helpers. The format is now implemented by `SubLedgerIdGenerator` (present on disk, uncommitted, not yet reviewed): `VN_<yyMMddHHmmss>_<rand4>`, used by `VendorTemplateLoader` (DB mode); `DB_VND_*` are test-case ids only. `resolveId` handles `DYNAMIC` and `ExcelVendorDataSource` calls it. `ApiVendorDataSource` still uses `API_VND_<millis%100000>`. |
| Prerequisite tables `invtaxregion`, `invtradegrp`, `findocterm`, `fintdssec`; filter `slapp='Y'`, `ext='N'` | `DbVendorDataSource` uses `admcmptax`, `fintradegrp`, `purtermmain`; `costapp='N' AND srctype IN ('S','G')`; no TDS section query; no `ext='N'` filters. |
| Validation SQL on `finsl_ou`, `finsl_gstin`, `finsl_tds`; columns `alias, cptype, indtype, pan, cpcategorycode` | `VendorDbValidator` selects only `slcode, slid, slname, glcode, clscode, cmpcode, tds_app`. The child tables and those columns appear nowhere in code — unverified. |
| API source calls `/api/v1/auth/token`, `/classes`, `/ledgers`, `/cities` via a fluent builder | Not what `ApiVendorDataSource` does. Real path: `PartyMasterWebApiClient`, `PartyRequestFactory`, `VendorMasterCreateRequest` (`PartyKind` shares one `VendorMaster/Create` body). |
| Lifecycle names `clickAddButton`, `executeSaveFlow`, `navigateToProcurementSetupSideMenu("Vendor")`, `ensureLoggedIn(Credentials)` | `clickAdd()`, `scenarioType.execute(data, add)` (legacy: `VendorSaveFlowSteps.fillAndSaveVendor`), method takes `SetupMenuType.VENDOR` (enum), `ensureLoggedIn(UserCredential)`. |
| `searchById`, `verifyRowPresent`, `verifyOnThisPage` on `VendorListPage` | Unverified (the list page is 16 lines). |
| Dry run performs HealthCheck, DB connectivity, zero browser | `fw.selection.dryRun` only reports the selection (`TestExecutionConfigFactory`, `AnnotationMethodInterceptor`). |
| `vendor-create` is runnable | Profile exists (pom.xml ~1151–1170) but is missing from `Jenkinsfile allowedProfiles()` and `docs/jenkins-profiles.md`. |
| Section 11 file map | Omitted real `CreateVendor`, `MergedProcVendorDataSupplier`, `*VendorDataSource`, `VendorFieldLabel`/`VendorTab`, `testng-vendor.xml` and the Phase 2 classes; lists non-existent `MergedCustomerData` etc. (Customer/Other/Employee/Channel DTOs and scenario enums are still not on disk.) |
| UI strings (`Add: Channel`), `clstype` letters | Only in the `SubLedgerDomain` enum; not checked against the UI. |

Also note the enum constant is spelled `MainModuleType.SALESDISTRUBTION` (sic).

---

### 3.1 Verified on the live DB (clone-staging, `clone-idealdb`, Postgres, read-only probe, 2026-11-20)

This replaces every `TODO(verify)` about `finsl` tables/columns below. The earlier "unverified" statements in Section 3 are resolved as follows.

| Question | Verified answer |
|---|---|
| Do `invtaxregion`, `invtradegrp`, `findocterm`, `fintdssec` exist? | **No.** Real tables: `admcmptax` (tax region), `fintradegrp`, `purtermmain`. `fintds_exception` and `fintdstype` exist. |
| Do `finsl_gstin` / `finsl_tds` exist? | **No.** GSTIN is on `finsl`: `cp_gstin_no`, `cp_gstin_date`, `cp_gstin_state_code`, `cp_category_code`. TDS: `finsl.tds_app`, `finsl.tdssrccode`; exceptions in `fintds_exception`. |
| Child / OU tables | `finsl_gl` (`code, slcode, glcode, ext`), `finsl_gl_site` (`code, finsl_gl_code, admsite_code, ext`), `finsl_ou` (`code, slcode, admou_code, termcode, fintradegrp_code, purtermmain_code, admsite_code, pricelistcode, purformcode, saltradegrp_code, salformcode, …`), `finsl_ou_site`, `finsl_loccode`, `finsl_back`, `finslop`. |
| Audit tables | `aud2_finsl`, `aud2_finsl_ou`, `aud2_finsl_ou_site`, `aud2_finslop` exist (whether `aud2_active_table` marks them active is still `TODO(verify)`). |
| Is `clstype` a `finsl` column? | **No.** It is on `admcls`, reached via `finsl.clscode`. Values present: `A, C, D, E, H, J, O, S, T`. |
| Extinct flag | `finsl.ext` (char 1). |
| Doc column → real column | alias → `abbre`; `cptype` → `companytype`; `indtype` → `industrytype`; `cpcategorycode` → `cp_category_code`; contact person → `bcp`; city → `bctname`; **no** `bmobile` column (phones are `bph1`–`bph4`). |
| Channel fields | `is_marketplace`, `ecomchnlcode` (marketplace channel code), `appl_inv_num_for_gst` (auto GST doc number), `recalculate_tax`. |
| Customer credit | `crdays`, `cramt`, `crtolerance`, `croverduedays`, `croverdueamt`. |
| Bank / cheque | `bankname`, `bankaccountno`, `bankmicrcode`, `bankifccode`, `bankrtgscode`, `chqlabel`. |
| Settings | `admcmptax_code`, `fintradegrp_code`, `purtermmain_code`, `admcurrency_code`, `purformcode`, `saltradegrp_code`, `salformcode`, `purchase_glcode`, `purchase_return_glcode`, `transporter_id`. |
| UDF | `udfnum01`–`udfnum10`, `udfstring01`–`udfstring39`. |

Consequences for the design in Section 4:
- Level 2 child checks are `finsl_gl`, `finsl_gl_site`, `finsl_ou` (+ `finsl_ou_site`) and `fintds_exception`. There is no GSTIN or TDS child table; GSTIN and TDS-applicable are Level 1 `finsl` columns.
- `clstype` is validated through a join to `admcls`, not on `finsl`.
- The original doc's Section 9 queries on `finsl_gstin` and `finsl_tds` must not be implemented.

### 3.2 Sub-ledger code found in the working tree (needs review before it is relied on)

Untracked files appeared under `fixture/master/*` (`SubLedgerScenarioType`, `VendorScenarioType`, `SubLedgerPredicateFactory`, `VendorFixtureFactory`, `VendorTemplateLoader`, `SubLedgerLiveDbRefs`, `SubLedgerIdGenerator`), `validation/db/master/*` (`SubLedgerDbContext`, `SubLedgerDbValidator`) and `flow/master/*`, written 2026-11-19 23:58 – 2026-11-20 00:01. They were not present when this review started. Against the verified schema above:

| Finding | Where | Why it matters |
|---|---|---|
| `FinSlDao.findBySlid` selects `clstype, alias, cpcategorycode, cptype, indtype, bmobile, bcity` | `FinSlDao` line 45, `FinSl` `@ColumnName`s | None of these columns exist on `finsl`. The query fails with a SQL error at runtime. Use `abbre`, `cp_category_code`, `companytype`, `industrytype`, `bctname`, and join `admcls` for `clstype`. |
| `FinSl` model maps the same non-existent columns | `FinSl.java` lines 34–62 | Same cause; `getClsType()` / `getBmobile()` / `getBcity()` can never be populated. |
| Level 2 and Level 3 only log "verified" | `SubLedgerDbValidator` lines 110–117 | No check runs, yet the report says "Level 2 child tables verified (finsl_gl, finsl_gstin, finsl_tds)". A false pass, and it names two tables that do not exist. Either implement the checks or log SKIP. |
| `ActualResultsHolder.get().setUiOwnerSite("1")` | `SubLedgerDbValidator` line 121 | Unrelated to sub-ledgers; looks like a placeholder. Actual Results are not populated for master data. |
| GST category is only logged, never asserted | `SubLedgerDbValidator` line 90–92 | Weak check; compare `cp_category_code` to the resolved category. |

These are recorded as findings, not fixed here. The docs label these classes as present but unverified.

## 4. Revised design

### 4.1 Contract fix
- `SubLedgerData` keeps only common getters (header id/name/alias, class, AR/AP ledger, billing/shipping, finance statutory, UDF, report fields) plus `SubLedgerDomain getDomain()`.
- Move `getExistingVendorId()` and the `Vendor*` types into `MergedProcurementVendorData`.
- New DTOs: `MergedCustomerData`, `MergedSubLedgerOtherData`, `MergedSubLedgerEmployeeData`, `MergedChannelData` (extra: isMarketplace, recalcTax, autoGstDoc, marketplaceCode). Consider a thin abstract base to avoid four-way field duplication.

### 4.2 Scenario enum + BiPredicate (mirror vouchers)

How vouchers do it today:
- **Common contract** `VoucherScenarioType<D,P,R>`: `D loadData(R refs)` and `boolean execute(D data, P page)`.
- **Behaviour BiPredicate** (layer A): each enum constant holds a template loader (`Function<Refs, Dto>`) and a `Supplier<BiPredicate<Dto, AddPage>>` from a `*PredicateFactory` (`POSITIVE_CREATE_BEHAVIOR`, `NEGATIVE_FORM_VALIDATION_BEHAVIOR`, `BOUNDARY_PASS_BEHAVIOR`, `INLINE_VALIDATION_BEHAVIOR`, …). Returns true when the record saved, or when the expected validation error was confirmed.
- **Selection BiPredicate** (layer B): `SHOULD_RUN = BiPredicate<Scenario, String methodName>` in each `*FixtureFactory`. Only `ArVoucherFixtureFactory` ends with `default -> true` (runs unlisted scenarios under every method); `ApVoucherFixtureFactory`, `GeneralVoucherFixtureFactory` and `VendorFixtureFactory` end with `default -> false`.
- In DB mode **there is no Excel row**; the scenario constant is the test case.

Sub-ledger design (package `com.gsl.utils.dataprovider.fixture.master`):
- `SubLedgerScenarioType<D extends SubLedgerData & InvocationData, P extends SubLedgerMasterWindow, R>` — same `loadData`/`execute` shape. Do not widen `VoucherScenarioType`'s `CashBankParent` bound; use a sibling interface.
- One enum per domain: `VendorScenarioType`, `CustomerScenarioType`, `SubLedgerOtherScenarioType`, `SubLedgerEmployeeScenarioType`, `ChannelScenarioType`.
- Shared `SubLedgerPredicateFactory` (generic over Dto/Add via `SubLedgerMasterWindow`; present on disk, uncommitted, not yet reviewed). Real static methods: `positiveCreateBehavior()`, `negativeFormValidationBehavior()` (does not call `finalizeAsserts`, does not assert the error text), `boundaryPassBehavior()` (returns the positive behaviour). Design intent per behaviour:
  - `positiveCreateBehavior()` — fill via shared flow, Save, post-save dialogs, verify save result, close, DB validation soft step, `finalizeAsserts`.
  - `negativeFormValidationBehavior()` — blank mandatory / duplicate ID / bad PAN / bad GSTIN; assert expected message (message assertion still to do).
  - `boundaryPassBehavior()` — max length name/ID, pin, mobile.
  - `CONDITIONAL_TAB_BEHAVIOR` (**Planned**, no method yet) — TDS applicable → source enabled; GST category → GSTIN required; Marketplace Yes → code required; Shipping = Billing copy.
  - `INLINE_VALIDATION_BEHAVIOR` (**Planned**, no method yet) — field-level errors without save.
  - Domain-specific predicates only where UI differs (Channel marketplace panel, Customer credit/sales tab).
- `*FixtureFactory` per domain with an explicit `SHOULD_RUN` case for **every** test method; end the switch with `default -> false` (as `VendorFixtureFactory` does) rather than the `default -> true` catch-all that only `ArVoucherFixtureFactory` has.
- Initial scenario catalogue (Vendor first; others take the applicable subset):
  `POSITIVE_MANDATORY_ONLY`, `POSITIVE_FULL_PROCUREMENT`, `POSITIVE_WITH_TDS_194Q`, `POSITIVE_GST_REGISTERED`, `POSITIVE_GST_UNREGISTERED`, `POSITIVE_SHIPPING_COPY_BILLING`, `NEG_BLANK_ID`, `NEG_BLANK_NAME`, `NEG_BLANK_CLASS`, `NEG_BLANK_AR_AP_LEDGER`, `NEG_DUPLICATE_ID`, `NEG_INVALID_PAN`, `NEG_INVALID_GSTIN`, `NEG_TDS_NO_SOURCE`, `BOUND_MAX_LEN_NAME`, `BOUND_MAX_LEN_ID`, `INLINE_EMAIL_FORMAT`; Channel: `CH_POSITIVE_MARKETPLACE`, `CH_NEG_MARKETPLACE_NO_CODE`; Customer: `CU_POSITIVE_CREDIT_LIMIT`; SL-Other/Employee limited to General + Finance tabs.
- Each scenario is a `CoverageCatalog` row (tier MANDATORY vs REGRESSION) with a new `SubLedgerExecutionGroup` and `-D…group` properties.

**Checklist: adding a new sub-ledger scenario** (derived from the voucher flow)
1. Add the constant to the domain `*ScenarioType` (`NEG_`, `BOUND_`, `POSITIVE_` prefixes).
2. Add the template loader method (`xxxTemplate(Refs)`), test-case id `DB_…`.
3. Reuse a behaviour from `SubLedgerPredicateFactory`; add a new `Supplier<BiPredicate<Dto, Add>>` only if the UI behaviour differs.
4. Add it to a `case` in the domain `SHOULD_RUN`.
5. Add the `CoverageCatalog` row and execution-group tier.
6. If new data is needed: extend `SubLedgerLiveDbRefs` and the Db data source's fresh-load step.
7. If it needs a new test method, add it and its name to `SHOULD_RUN`.
8. Update docs and the suite XML.

### 4.3 Data sources (tri-source; data gathering only)
- **DB:** scenario enum drives data. `DbVendorDataSource` now does this (present on disk, uncommitted, not yet reviewed): `VendorFixtureFactory.scenariosFor(method)` → one placeholder per scenario → after login `SubLedgerLazyLoader` → `loadFreshForScenario` → `scenarioType.loadData(refs)` from `SubLedgerLiveDbRefs` (class by `clstype='S'`, AR/AP GL, tax region `admcmptax`, trade group `fintradegrp`, term `purtermmain`, ...). **Planned, not wired:** `DataAvailabilityGuard.selectOrBackfill` with backfill (reuse `PartyBackfill`, `TdsVendorBackfillStrategy`) and `DataClaims`; data shortage → `SkipException` is only approximated by `CreateVendor` skipping when the lazy load throws.
- **Excel:** keeps working (`ExcelVendorDataSource`; scenario type null → `CreateVendor` defaults to `POSITIVE_FULL_PROCUREMENT` / `NEG_BLANK_ID`).
- **API:** reuse `PartyMasterWebApiClient`/`PartyRequestFactory`; `PartyKind` covers Supplier/Channel/Staff. `CustomerApiClient` and `SubLedgerOthersApiClient` exist.
- **Unique ID:** `SubLedgerIdGenerator` (VN/CU/SO/SE/CH + timestamp + random) exists (present on disk, uncommitted, not yet reviewed) and `ExcelVendorDataSource` calls `resolveId` for `DYNAMIC`; a `DataClaims` claim is still Planned.

### 4.4 DB validation layer

**State at review time.** `VendorDbValidator` (54 lines, one static call from the old `CreateVendor`; it still exists but the current `CreateVendor` no longer calls it, and `SubLedgerDbValidator` is present on disk, uncommitted, not yet reviewed):
- two hard asserts (row exists, `slid` matches) and one log line printing fetched values;
- no assert on `slname`, `clscode`, `glcode`, `tds_app`, `cmpcode`, PAN, GSTIN, alias or extinct flag;
- no child tables, no levels, no soft assertions;
- no reporting hooks (`DatabaseLogger`, `ActualResultsHolder`, "DB Validation" category), no `StepExecutor`/`softStep` wrapper;
- no `db.available=no` API fallback;
- `FinSlDao` selects only `slcode, slid, slname, glcode, clscode, cmpcode, tds_app`.

**How GV/AP/AR do it (to mirror).**
- Orchestrators with levels: GV L1 `finvchmain` → L2 `finvchdet` → L3 `finpost` → L4 `fincosttag` → date consistency; AP/AR use shared single-table validators.
- Context objects (`VoucherDbContext`, `ApVoucherDbContext`) built with pre/post state and `saveStartTime`.
- Soft assertions; hard assertions only for existence/single-row fetch.
- Reporting: `assignCategory("DB Validation")`, `DatabaseLogger.validationStart/checkPassed/checkFailed`, per-level banners, `ActualResultsHolder`.
- Invoked from the predicate factory through `VoucherSaveFlowSteps.databaseValidation` as a soft step, gated by `ValidationSwitches.run(DB)` (`validation.db.enabled` + `report.validation.db.enabled` + `db.available`).
- No-DB path: `validation.nodb.mode=API` runs an API read-back; `SKIP` logs `ExtentLogger.skip`.

**Sub-ledger design** (package `com.gsl.validation.db.master`):
1. **Orchestrator** `SubLedgerDbValidator.validate(SubLedgerDbContext)` with `SoftAssertions`:
   - **L1 `finsl` header** (`FinSlValidator`): `slid`, `slname`, alias, `clscode`, `glcode`, `cmpcode`, `clstype` per `SubLedgerDomain`, extinct flag, PAN, GST category, `tds_app`, address/contact/city/state/pin, bank fields, Channel flags, Customer credit limit/days.
   - **L2 child tables** — one small validator + DAO each: `finsl_gl`, `finsl_gl_site` (DAOs exist), GSTIN, TDS exceptions (`FinTdsExceptionDao` exists), OU mapping, UDF. **Only add tables/columns confirmed on the live DB; mark the rest `TODO(verify)` and gate them.**
   - **L3 Procurement/Sales settings** (tax region, trade group, term, form, currency, credit) — conditional on `SubLedgerDomain` and the tab-present matrix.
   - **L4 negative checks** — NEG scenarios leave no `finsl` row; duplicate-ID leaves exactly one row (count query).
2. **Expected values** from the DTO getters; names resolved to codes via `FinAccClassDao`, `FinGlDao`, `FinSlGlDao`; a `SubLedgerExpectation` helper per scenario (positive = full compare, NEG = not persisted, conditional tab = field present/absent).
3. **Context** `SubLedgerDbContext` (`@Builder`: domain, slid, slcode, testData, saveStartTime) + `SubLedgerDbContextBuilder`; capture `saveStartTime` before Save for `creation_dt` tolerance.
4. **Reporting:** category "DB Validation", `DatabaseLogger.*`, `ReportLogger.db("── Level N …")`, `ActualResultsHolder`, a master section in `ActualResultsLogger` (Column / Expected / Actual / Status per table), `DbGatheringExtentLogger` overload for sub-ledger DTOs (the DTO already has `dbGatheringLog`).
5. **Flow integration:** `databaseValidation(ctx, slid -> …)` as a `softStep(..., Kind.DATABASE)` so failures join one `CombinedValidationError`; gated by `ValidationSwitches.run(Area.DB)`; called from `POSITIVE_CREATE_BEHAVIOR`, not from the test class.
6. **No-DB / API mode** (e.g. qaprod: `db.available=no`, `validation.nodb.mode=API|SKIP`): `SubLedgerApiStateChecks` reads back through the party list/rootview API (`PartyMasterWebApiClient`, `VendorApiClient`, `CustomerApiClient`, `SubLedgerOthersApiClient`), reported via `ApiValidationReporter` as "API Validation".
7. **Snapshot / Edit (phase 2; out of scope until a sub-ledger Edit test is requested).** The snapshot engine is voucher-bound (`DocumentContext` needs `vchcode`/`VoucherType`; `Aud2SnapshotDao` allowlist is four voucher `aud2_*` tables). Reuse the generic `SnapshotService.captureOneTable`, `ColumnRule`, `ExpectedChangeSet`, `DiffEngine` with a new `SubLedgerPersistenceMapFactory` (`finsl`, `finsl_gl`, `finsl_gl_site`) and a slcode-keyed context. Confirm `aud2_finsl` exists in the audit registry first; otherwise use before/after `finsl` snapshots only.
8. **DAO additions** (read-only, JDBI conventions): extend `FinSl` + `FinSlDao` (`clstype`, extinct flag, alias, PAN, GST, address, bank columns), add `findBySlid`, `countBySlid`; new DAOs per confirmed child table. Remove the inline SQL fallback from `VendorDbValidator`.
9. **Unit tests** (run with `-Denv=clone-staging`): expectation builder per scenario × domain, domain/tab applicability matrix, NEG "not persisted" logic, `ValidationSwitches` gating.
10. **Docs:** add the validators to `docs/data/DATABASE_GUIDELINES.md` and `docs/ai/VALIDATION_CHECKLIST.md`.

### 4.5 Extent report structure with `StepExecutor`

**State at review time (before the Phase 2 code on disk).** `CreateVendor` ran login / navigate / `clickAdd` bare; only the five fill/save blocks in `VendorSaveFlowSteps` used `StepExecutor.step`, and `VendorDbValidator` logged flat with hard asserts. Now `CreateVendor` wraps login/navigate/open-form in `StepExecutor.step` and calls `DbGatheringExtentLogger` + `SubLedgerExtentDescriptionLogger` (present on disk, uncommitted, not yet reviewed, not run live); the remaining points below still apply until a live run shows otherwise. There is no Test Data Resolution node, no Expected/Actual Results, no sentence title (`FinanceDomainReporter.supports()` matches only the three voucher DTOs), no post-save steps, no `finalizeAsserts`/`CombinedValidationError`. (Voucher reports have no "Pre-requisites" or "Business Validation" node either, so parity does not require them.)

**`StepExecutor` facts to design against.**
- `step(name, action)` — child node, throws on failure, node renamed with duration, screenshot deferred (`report.screenshots.mode`).
- `stepSoft(name, action)` — returns the `Throwable` instead of throwing.
- `group(name)` / `stepUnder(parent, name, action)` — empty parent node for per-row/per-panel grouping.
- `call(name, supplier)` — value-returning step.
- `StepSummaryBuffer.record(...)` — green "Summary" box; `renderSummaryAsChildNode` for a trailing node.
- There is no `Kind` enum or skip support in `StepExecutor`. `Kind {UI, DATABASE, SNAPSHOT, OTHER}` and `softStep` live in `VoucherSaveFlowSteps` / `CombinedValidationError`. A `SkipException` turns a step red.
- Page-object methods are **not** auto-reported; `LoggingAspect` only writes `trace.log`. Steps are explicit in flow code.

**Target node tree for every sub-ledger create test** (same order as GV):
1. Root node from the listener: title `[<TestCaseId>-NN] <sentence> [i/n]`, correlation / profile / user-pool lines.
2. `Login to Application`.
3. (DB/API placeholder) `Test Data Gathering` / `API Test Data Gathering` → child nodes `📋 Test Data Resolution` and `🔍 SQL Queries Executed`.
4. Flat on root: header table + **Expected Results** from a new `SubLedgerExtentDescriptionLogger` (per-domain subclasses mirroring `VoucherExtentDescriptionLogger`; `expectedRows(data)` shared with the coverage xlsx; negative scenarios show the UI error and "no `finsl` row").
5. `Open <Module> → <Entity> List` and `Open Add Form`, each wrapped in a step.
6. `Capture blank-form UI state` (in scope, not optional; see UI validation below and [SUBLEDGER_UI_VALIDATION_PLAN.md](SUBLEDGER_UI_VALIDATION_PLAN.md)).
7. Scenario behaviour, one step per tab, each recording a `StepSummaryBuffer` line: `Fill Header (ID/Name/Alias)`; `Fill General Tab` (groups: General Info / Class / Billing / Shipping); `Fill Procurement Tab` (groups: Doc / Item / Price / Order / Payment / Logistics, domain-conditional); `Fill Sales Tab`; `Fill Finance Tab` (groups: Statutory / Ledgers / General Ledger / TDS); `Fill Production Tab`; `Fill UDF Tab`. Tabs a domain does not have are not rendered (not a skip).
8. `Click Save`, `Handle Post-Save Dialogs` (the OK popup is currently swallowed in a try/catch — make it a named step with a summary), `Verify Save Result`, `Close Master Window`, `Logout (deferred)`.
9. Validation, all `softStep(ctx, name, Kind, …)` so failures defer into one `CombinedValidationError`: `UI Validation` (in scope); `Database Validation` (Section 4.4, with `Level N` banners); `Database Snapshot Validation` (Edit only); or, when `db.available=no`, `API Validation`; then `Finalize save assertions`.
10. Listener tail: `Test Result`, **Actual Results** (new sub-ledger section — one table per DB table), failure RCA banner, `Logs & Diagnostics`, `Runtime Snapshot`.

**Implementation items.**
- Extract the soft-step machinery (`deferred`, `softAssert`, `softStep`, `databaseValidation`, `finalizeAsserts`) from `VoucherSaveFlowSteps` into a domain-agnostic helper used by both voucher and sub-ledger flows; voucher classes keep their API and delegate. The "copy the pattern" alternative is what `SubLedgerSaveFlowSteps` currently is (present on disk, uncommitted, not yet reviewed): a **known duplication gap** against `docs/conventions/no-duplication.md` to be removed by this extraction. Generic mechanics stay free of domain types per `docs/conventions/utility-layering.md`.
- Register sub-ledger DTOs in `FinanceDomainReporter.supports()` (or a new `MasterDomainReporter`) and add a `SubLedgerDescriptionBuilder` for the title sentence, e.g. "Create Vendor <name> with TDS 194Q, GST registered".
- `@FrameworkAnnotation(module, subModule, operation=CREATE)` and `@TestCaseId` per test so each domain gets its own shard report; categories `DB Validation`, `User: …`.
- Moving login / navigate / open-form into steps touches all five tests and the existing `CreateVendor`.
- Respect `report.debugLogs.extentVisible`, `report.validation.*.enabled`, `report.screenshots.mode`; new report flags go in `report.properties` / `ReportConfig`, not code.
- **UI validation (in scope, not optional; detailed in [SUBLEDGER_UI_VALIDATION_PLAN.md](SUBLEDGER_UI_VALIDATION_PLAN.md)).** Earlier drafts called this phase 3 / optional; the cause of that omission was that the how-to docs never made UI validation a required part of a new screen. The common stage is voucher-shaped: `UiStyleScope` accepts only a `VoucherDomain`, there is no sub-ledger sheet in `UiStyleBaseline.xlsx` (it would be needed in every `env/*` copy), and a `SubLedgerUiSpec` is required. Missing baseline rows render as a visible SKIP by design.

---

## 5. Critical files

**Pattern to reuse** (under `src/main/java/com/gsl/`):
`utils/dataprovider/fixture/finance/` — `VoucherScenarioType`, `ArVoucherScenarioType`, `ArVoucherPredicateFactory`, `ArVoucherTemplateLoader`, `CoverageCatalog`; `utils/dataprovider/fixture/ArVoucherFixtureFactory`; `utils/dataprovider/MergedFinArVoucherDataSupplier`; `database/DataAvailabilityGuard`, `database/reservation/DataClaims`; `flow/Finance/Operations/Common/VoucherSaveFlowSteps`; `validation/db/finance/GeneralVoucherDbValidator`; `validation/CombinedValidationError`; `reports/StepExecutor`, `DbGatheringExtentLogger`, `ActualResultsLogger`, `VoucherExtentDescriptionLogger`.

**Modify:** `testdata/dto/SubLedgerData`, `MergedProcurementVendorData`, `DbVendorDataSource`, `ExcelVendorDataSource`, `ApiVendorDataSource`, `MergedProcVendorDataSupplier`, `VendorSaveFlowSteps`, `VendorDbValidator`, `FinSl`/`FinSlDao`, `CreateVendor`, `NavigationUtils`, `pom.xml`, `Jenkinsfile`, `docs/jenkins-profiles.md`, `SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md`.

**New:** scenario enums, `SubLedgerPredicateFactory`, `*FixtureFactory`, template loaders, `SubLedgerLiveDbRefs`, `SubLedgerExecutionGroup`, four DTOs, four tests, four suites, Sales & Distribution menu enum, DB validation package, `SubLedgerExtentDescriptionLogger`.

---

## 6. Phasing

1. Doc corrections + `SubLedgerData` decoupling (compile only).
2. Vendor on scenario enum / BiPredicate (DB mode), Excel kept. Build the DB validation layer (Section 4.4 items 1–6, 8) for `finsl` and restructure the Vendor report to the Section 4.5 node tree. Prove with `-Dfw.selection.dryRun`, then one positive and one negative scenario on clone-staging.
3. Extract shared pieces; add Sub Ledger Other and Employee (Finance navigation exists, smallest tab set).
4. Customer, then Channel (Sales & Distribution navigation already exists).
5. Profiles, Jenkins, docs; API-mode parity last.

UI validation rides along rather than trailing: the `UiStyleScope`/baseline generalisation and the Vendor blank-form stage land with phase 2, and each domain's `SubLedgerUiSpec` lands with that domain in phases 3-4 (detailed phasing in [SUBLEDGER_UI_VALIDATION_PLAN.md](SUBLEDGER_UI_VALIDATION_PLAN.md) section 6). All Planned; no UI-validation code exists for masters.

## 7. Verification

- `.\mvnw.cmd test-compile`.
- Unit tests with `-Denv=clone-staging`: ID generator, `SHOULD_RUN` mapping (every scenario × method), enum ↔ `CoverageCatalog` completeness, expectation builders.
- Dry run per profile: `.\mvnw.cmd test -Pvendor-create "-Denv=clone-staging" "-Drunmode=local" "-Dfw.selection.dryRun=true"` — confirms selection only.
- Live: re-run only the new/failed scenarios (no full-suite follow-up); check the `finsl` row; confirm child-table names on the live DB before adding those asserts.
- Doc audit with the `doc-auditor` agent after the doc rewrite.

## 8. Assumptions to confirm

- Sub-ledger scenario layers mirror vouchers; a sibling interface avoids widening `VoucherScenarioType`.
- `DYNAMIC` ID resolution is implemented in `SubLedgerIdGenerator.resolveId` and called by `ExcelVendorDataSource` (present on disk, uncommitted, not yet reviewed).
- Legacy untracked `Vendor*Tab` classes: recommend deleting after confirming no references.

---

## Source of Truth
`CreateVendor`, `SubLedgerPredicateFactory`, `VendorFixtureFactory`, `SubLedgerIdGenerator`, `DbVendorDataSource`, `ApiVendorDataSource`, `ArVoucherScenarioType`, `GeneralVoucherDbValidator`, `StepExecutor`; revised design in [SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md](SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md); worked example in [MASTER_CREATE_TEST_EXAMPLE.md](../../examples/MASTER_CREATE_TEST_EXAMPLE.md).

## Status
Review + plan; `TODO(verify)` items are being resolved against the live DB (see the revised architecture doc, Section 5.1).

## Last Reviewed
2026-11-20

## Known Gaps
Items marked `TODO(verify)` above remain open until replaced with confirmed table/column names; no live UI run was done. Phase 2 classes are present on disk, uncommitted, not yet reviewed; `CustomerScenarioType`, `SubLedgerOtherScenarioType`, `SubLedgerEmployeeScenarioType`, `ChannelScenarioType`, the four `Merged*Data` DTOs, `SubLedgerExecutionGroup`, `SubLedgerApiStateChecks` and `SubLedgerDescriptionBuilder` are not on disk. Section 3.1/3.2 were not re-verified in this pass. UI validation for the master forms is in scope but not implemented (`SubLedgerUiSpec`, `SubLedgerUiValidationStage`, `SubLedger` baseline sheet); master DOM, labels and window titles are unverified.
