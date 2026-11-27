# Change Impact Analysis

Run this before any change beyond a trivial edit. Output: a short impact list in the plan.

## 1. What to identify
- Start from the graphify graph (`graphify-out/GRAPH_REPORT.md`, `/graphify`) for dependents and hubs, then **verify against the latest code** with Grep and `git status` / `git ls-files -o --exclude-standard src`: the graph is built from one commit and misses uncommitted or untracked classes (see [AI_TASK_WORKFLOW](AI_TASK_WORKFLOW.md) section 2).
- Classes that depend on what you change (Grep for usages; for hubs see below).
- Reusable utilities already available (avoid duplicates).
- Shared components (voucher bases, `SeleniumUtils`, `WaitUtils`, popups).
- Test impact: which tests/profiles exercise it (`pom.xml` profiles, `testng-*.xml`).
- Data impact: Excel sheets/columns, `exceldata.properties` keys, per-env `data/` copies, DB queries.
- API impact: `WebApiEndpoints`, factories, clients, schemas in `src/test/resources/api-schemas`.
- UI impact: locators, enums, navigation, popups; UI validation (spec, stage, `UiStyleScope`, baseline sheet in every env copy of `Finance/UiStyleBaseline.xlsx`).
- DB impact: DAOs/queries (read-only), tables, tenant/OU/site filters.
- Parallel impact: `ThreadLocal` use, claims/reservations, `UserPool`/`SessionPool` capacity.
- Reporting impact: step names (`StepExecutor`), Extent node names, coverage catalog.
- Regression scenarios to run.

## 2. High fan-in hubs (extra care)
`MergedFinanceApVoucherData`, `ConfigFactory`, `MergedFinanceGeneralVoucherData`, `ReportLogger`, `JavascriptExecutorUtils`, `SeleniumUtils`, `ApiConfig`, `MergedFinanceArVoucherData`, `GeneralVoucherExpenseIncomeDetail`, `Log` (graph report, 2026-11-03). A change here can ripple through AP/AR/GV and the report.

## 3. Impact tree: adding a voucher operation
```text
New Voucher Operation
├── Test class (com.tests.Finance.Operations.Vouchers)  + @FrameworkAnnotation/@TestCaseId
├── Scenario enum + templates/fixtures (utils.dataprovider.fixture.finance)
├── Data supplier + TestDataSource (Excel / Db / Api flavours)
├── Flow steps (flow.Finance.Operations.Common)
├── List/Add page + components + popups (pages, pagecomponent)
├── Label enums / locators (pages.enums, Loc)
├── DB validators / snapshot change sets (validation.db, validation.snapshot)
├── Audit check: *ChangeSets (aud2 expectations), VoucherPersistenceMapFactory / Aud2SnapshotDao.AuditFk if a new table, API audit checks if db.available=no, @FrameworkAnnotation(features=AUDIT) (docs/ai/AUDIT_CHECK_GUIDE.md)
├── API client / factory / endpoint (api.*) if API-capable
├── UI validation: VoucherUiSpec subclass + uiStage() on the Add page + UiStyleScope.set + baseline sheet rows (Finance/UiStyleBaseline.xlsx, every env copy)
├── Backfill strategy (database.finance) if data can run out
├── CoverageCatalog + Voucher_Coverage_Results.xlsx
├── Suite XML + pom profile + Jenkinsfile allowedProfiles() + docs/jenkins-profiles.md
└── Docs: module md, coverage matrix
```

## 4. Impact tree: adding a new Setup/master screen
Menu enum (+ `SubModuleResolver` registration) → navigation → page(s) → enums/locators → row POJO + `Merged*Data` + converters → Excel + config key + per-env copies → supplier → test → suite/profile → docs. See `NEW_TEST_FROM_SCRATCH_GUIDE.md`. A create/edit/delete master screen is **not** only this chain; the full tree is:
```text
New master screen / operation
├── Menu enum (+ SubModuleResolver) → NavigationUtils → pages / tabs / panels → label enums + Loc
├── Scenario enum (*ScenarioType) + *TemplateLoader  (utils.dataprovider.fixture.<finance|master>)
├── Behaviour predicates (*PredicateFactory, Supplier<BiPredicate<Dto,Add>>) and SHOULD_RUN selection (*FixtureFactory)
├── Data sources (Excel / Db / Api) + *LiveDbRefs + backfill + claims; row POJO, Merged*Data, Excel + exceldata key + env copies
├── Flow steps (flow.*, StepExecutor node tree, softStep / finalizeAsserts)
├── UI validation: SubLedgerUiSpec + SubLedgerUiValidationStage (on disk 2026-11-24; `SubLedger` baseline sheet rows TODO(verify)), UiStyleScope.set(SubLedgerDomain), 'SubLedger' baseline sheet + new columns in every env UiStyleBaseline.xlsx, UiValidationReporter.nodeRank
├── DB validators + DAOs + context (validation.db.<module>, database.dao); API validators if db.available=no
├── Audit check: masters now use the generalised engine (SubLedgerPersistenceMapFactory, SubLedgerDocumentContextResolver, SubLedgerCreateChangeSets, aud2_finsl Level 4): extend those (docs/ai/AUDIT_CHECK_GUIDE.md case D)
├── Reports: *ExtentDescriptionLogger, DbGatheringExtentLogger, ActualResultsHolder, FinanceDomainReporter.supports, step names
├── CoverageCatalog + *ExecutionGroup + coverage matrix doc
├── Suite XML + pom profile + Jenkinsfile allowedProfiles() + docs/jenkins-profiles.md
└── Docs: module doc (docs/modules/...), checklist, DECISION_LOG
```
Sub-ledger specifics (Vendor plus Customer/Channel/Other/Employee tests, data sources and suites now exist on disk as of 2026-11-24, not run live; `TODO(verify)` tables; per-level DB summary gap: `../data/DATABASE_GUIDELINES.md` 8.1c): `../modules/master/SUBLEDGER_REVIEW_AND_REVISED_PLAN.md`.

## 4a. Impact tree: DB schema change (new/renamed/removed column or table)
```text
Column/table change
├── DAOs (database/dao/**): explicit column lists in @SqlQuery; `SELECT *` users
├── Models (model/**): fields, @ColumnName; a removed column breaks mapping, a new column is ignored silently
├── Hand-written validators (validation/db/**): add assertion (expected-from-data, no null guard), level summary box, Actual Results row
├── Snapshot engine (validation/snapshot/**): TableRule/ColumnRule/*ChangeSets - classify the column; VoucherPersistenceMapFactory; Aud2SnapshotDao.AuditFk for a new aud2_ table
├── Audit: aud2_active_table / aud2_active_tab_col.exclude_update_of_column (live DB config, ExcludedAuditColumnsResolver)
├── Data sources / *LiveDbRefs queries that select the table; env copies where the schema differs
└── Docs: DATABASE_GUIDELINES 8.4a/8.5, module doc
```
Find users with `grep -rn "<table>" src/main/java/com/gsl/{database,validation,utils/dataprovider}`.

## 5. Impact checklist output (paste into plan)
| Area | Impacted? | Files | Verification |
|---|---|---|---|
| Test layer | | | |
| Flow / UI | | | |
| API | | | |
| Data / Excel | | | |
| DB | | | |
| Parallel / pools | | | |
| Reporting / coverage | | | |
| Suites / profiles / Jenkins | | | |
| Docs | | | |

## 6. Typical regression selections
| Change area | Minimum regression |
|---|---|
| Shared UI util (`SeleniumUtils`, `WaitUtils`) | `-Psmoke` plus one GV/AP/AR mandatory profile |
| Voucher bases / popups | `gv-mandatory`, `ap-mandatory`, `ar-mandatory` |
| Config / session code | `smoke` + a parallel mandatory profile |
| API client / factory | unit tests (`-Dtest=...` with `-Denv=clone-staging`) + `gv-api` / `ar-api` |
| Report / listener | any suite; inspect `reports/runs/<runId>` |
| UI validation (`UiStyleBaseline`, `UiStyleScope`, `UiComponentValidator`, `UiValidationReporter`) | `UiValidationStandardsTest`, `UiSoftAssertGuardTest` (`-Denv=clone-staging`), then `gv-mandatory`, `ap-mandatory`, `ar-mandatory` and compare UI Validation counts |

## Source of Truth
`graphify-out/GRAPH_REPORT.md`, `pom.xml` profiles, `Jenkinsfile`.

## Status
Partially Verified

## Last Reviewed
2026-11-20

## Known Gaps
The master-screen tree above was added from the sub-ledger review (2026-11-19). The Vendor sub-ledger classes in it are present on disk, uncommitted, not yet reviewed (checked 2026-11-20); Customer/Other/Employee/Channel classes were Planned then and exist on disk as of 2026-11-24.
The regression table is guidance, not a measured dependency matrix.
UI validation entries for masters (`SubLedgerUiSpec`, `SubLedgerUiSpecRegistry`, `SubLedgerUiValidationStage` are on disk as of 2026-11-24; the `SubLedger` baseline sheet rows are `TODO(verify)`), design in ([SUBLEDGER_UI_VALIDATION_PLAN](../modules/master/SUBLEDGER_UI_VALIDATION_PLAN.md)).
