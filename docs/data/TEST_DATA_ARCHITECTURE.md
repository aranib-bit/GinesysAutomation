# Test Data Architecture

## 1. Modes
`testdata.source` (`com.gsl.enums.TestDataSourceMode.from`, case-insensitive) = `EXCEL` | `DB` | `API`. Set per environment in `env/<env>/config.properties` (`staging`, `clone-staging`, `feature-*` = DB; `qaprod` = API). It is independent of `db.available` and of whether the test drives UI or WebAPI (see [API_AUTOMATION_ARCHITECTURE](../api/API_AUTOMATION_ARCHITECTURE.md)). "Hybrid" is not a mode: it is DB/API gathering plus API backfill when a shortfall occurs.

```mermaid
flowchart TD
    A[Test method] --> B[@DataSupplier Merged*DataSupplier]
    B --> C{testdata.source}
    C -->|EXCEL| D[Excel*DataSource - ZeroCell/POI]
    C -->|DB| E[Db*DataSource - JDBI read-only]
    C -->|API| F[Api*DataSource - WEBAPI fixtures]
    D --> G[Thin placeholders + invocationIndex / TestCaseId]
    E --> G
    F --> G
    G --> H[loadFreshForScenario - *LazyLoader after login]
    H --> I[DocumentSelector.selectAtomic + DataClaims reservation]
    I -->|shortfall| J[DataAvailabilityGuard -> BackfillStrategy -> retry once]
    I --> K[Test execution with UserCredential]
    J --> K
    K --> L[Validation]
    L --> M[Release claims]
```

## 2. Suppliers
In `com.gsl.utils.dataprovider`: `MergedFinApVoucherDataSupplier`, `MergedFinArVoucherDataSupplier`, `MergedFinGeneralVoucherDataSupplier`, `MergedFinAccGroupDataSupplier`, `MergedAccountClassLifecycleDataSupplier`, `MergedAccountGroupLifecycleDataSupplier`, `MergedInvGroupDataSupplier`, `MergedInvItemDataSupplier`, `MergedReceiptDataSupplier`, `MergedProcVendorDataSupplier` (Vendor master; scenario-enum flow is Planned). They use `io.github.sskorol` `@DataSupplier` (library `test-data-supplier`); names e.g. `FinanceGeneralVoucherData` (`runInParallel=false`), `FinanceGeneralVoucherDataApi` (`runInParallel=true`).
- The supplier switches on `testDataSource` and then on the **test method name** (e.g. `revertGeneralVoucher`, `editGeneralVoucherHeader`, `deleteGeneralVoucher`) to pick a `TestDataSource<T>` from `utils/dataprovider/source/finance/`.
- Source families: GV (`ExcelGeneralVoucherDataSource`, `…Edit…`, `…Revert…`, `DbGeneralVoucher*`, `ApiGeneralVoucher*`), AP (`ExcelApVoucher*`, `DbApVoucher*`, `ApiApVoucherDataSource`, `ApiApVoucherLifecycleDataSource`), AR (`ExcelArVoucherDataSource`, `DbArVoucher*`, `ApiArVoucher*`).
- **Two-phase pattern:** thin placeholders at `@DataSupplier` time, live DB/API resolution in `loadFreshForScenario` (`*LazyLoader`), done *after login* because some sources make an XHR in the page context.
- `TestCaseId` = `String.format("%s-%02d", @TestCaseId.value, invocationIndex)` → `FIN-GV-EDIT-HEADER-01`.
- Data-load failure → `SkipException` plus Extent entry `[DataProvider Failure] <method>`.
- Filters: `ApiRowFilter` (`gv.onlyIndexes`, `arv.onlyIndexes`), `gv.group`, `gv.tag`, `gv.edit.group`, `apv.group`, `apv.tag`, `arv.group`, `api.rows`.

### 2.1 Scenario enum, FixtureFactory, template loader
For create/edit/delete screens use the scenario-enum flow rather than an Excel-only supplier. **In DB mode there is no Excel row: the scenario enum constant is the test case.** `*FixtureFactory.scenariosFor(method)` (`utils/dataprovider/fixture/`, gated by `SHOULD_RUN`) emits one placeholder per scenario; the constant's template loader (`ArVoucherTemplateLoader`, `GeneralVoucherTemplateLoader`, `ApVoucherTemplateLoader` in `fixture/finance`) builds the DTO from live refs after login (`*LazyLoader`). `CoverageCatalog` (`fixture/finance`) lists every scenario with its tier for the coverage workbook. Excel mode keeps the Excel row path. See [DESIGN_PATTERNS](../architecture/DESIGN_PATTERNS.md) section 13 and [DATA_SELECTION_RULES](DATA_SELECTION_RULES.md) section 4.1.

## 3. Excel
- Reader: **ZeroCell** (`XlsxReader.withTarget(X.class)`, `@Column(name=...)` DTOs) for row mapping; **Apache POI** for `UsersList.xlsx` (`UserCredentialLoader`), optional columns (`OptionalColumnMerger`), `ExportedExcelReader`; reports via `XlsxBook`.
- Rows joined by `TestCaseID`, expanded by `InvocationCount`.
- Paths: `config/exceldata.properties` keys (`mastertestcase.path`, `receipts.path`, `inventorygroup.path`, `inventoryitem.path`, `arVoucherPath`, `apVoucherPath`, `generalVoucherPath`, `finAccGroupPath`, `finAccGroupLifecyclePath`, `finAccountClassLifecyclePath`, `procVendorPath` (`Procurement/Setup/Vendor.xlsx`), `userslist.path`, `uiStyleBaselinePath`) resolved by `EnvExcelPathConverter` to `env/<env>/data/<path>`.
- Workbooks per env (`env/<env>/data/`): `MasterTestData.xlsx`, `UsersList.xlsx`, `Finance/{ApVoucher,ArVoucher,GeneralVoucher,UiStyleBaseline}.xlsx`, `Finance/Setup/*.xlsx`, `Inventory/{Item,ItemGroup}.xlsx`, `Procurement/{GRC,Receipts}.xlsx`, `Procurement/Setup/Vendor.xlsx`.
- **Rule:** Excel holds scenario data. UI labels/button texts live in enums (see `docs/ui/ENUM_AND_LABEL_STANDARDS.md`). Expected UI style values live in `UiStyleBaseline.xlsx` (key-only `FieldStyleSpec`).

## 4. Users and context isolation
`UserPool` (`com.gsl.testdata`) hands each test its own `UserCredential` (record: username, password, `Set<UserType>`, `LoginType`, `ExecutionSet`, `groupId`) from `UsersList.xlsx` sheet `Users` (`username, password, usertype, logintype`; optional `executionset`, `groupid`).
- `UserType` = UI, WEBAPI, PUBLICAPI, PERF. Only `[UI, WEBAPI]` may be a multi-type (shared lock); PERF/PUBLICAPI stand alone. `LoginType` = ERP | SSO.
- `acquireSet1User(type)`, `acquireForWebApi(label)`, `getSet2Group(groupId)` + `CyclicBarrier` for SET-2 concurrent groups; starvation warnings at `pool.warn.at.seconds` (300), timeout `pool.acquire.timeout.seconds` (600) → `UserPoolAcquisitionTimeoutException`. `userpool.excluded.usernames` excludes users.
- `SessionPool` capacity = UI users − `datafallback.userPool.backfillHeadroom`. Details: [../architecture/DESIGN_PATTERNS.md](../architecture/DESIGN_PATTERNS.md).
- `@DataSupplier(runInParallel=true)` spawns per-method pools whose threads die holding users; keep it false unless `SessionPool`/`SuiteDataLoader` account for it (known incompatibility with session reuse).

## 5. DB-mode specifics
`SuiteDataLoader` (only when `testdata.source=DB`) pre-loads `DbIdQueue` ID queues (keys in `DbIdQueueKeys`, e.g. `AR.CREATE`, `AP.EDIT`) from `mdmenu`, `mdmenuappoperation`, `mdappoperation`. `DbQueryBuffer` buffers SQL narrative lines during gathering and flushes them in a `finally` into the report node "Database Data Gathering"/"Test Data Resolution" (mirror this pattern for new Db sources).

## 5a. Rule: every supplier implements all three modes, no silent fallback
A supplier for a test (e.g. `MergedProcVendorDataSupplier`) must return a real `TestDataSource<T>` for `EXCEL`, `DB` **and** `API`, written as an exhaustive `switch` over `TestDataSourceMode` with an explicit `case` per mode and **no `default` that falls back to Excel**; `TestDataSourceMode.from(...)` already throws for an unknown value, so a fallback only hides a missing implementation. One mode's failure is never caught and answered with another mode's data. All three sources return the same DTO and `TestCaseId` set. API mode means data gathered through the WebAPI (lookups, pre-created records, unique ids) while the test still runs through the UI (data source, run mode and validation stay separate). A mode that is not implemented may exist only as a loud `UnsupportedOperationException` naming the mode and is an **open gap that blocks "done"**. Recipe and done-when: [NEW_TEST_FROM_SCRATCH_GUIDE](../ai/NEW_TEST_FROM_SCRATCH_GUIDE.md) Step 6c.
**Current gaps (read 2026-11-25):** `ApiVendorDataSource.load` / `loadFreshForScenario` throw `UnsupportedOperationException("Vendor WebAPI data source is not yet implemented — use testdata.source=DB or EXCEL.")` on purpose (VR-06: no fabricated references), so Vendor runs with `testdata.source=API` fail; `MergedProcVendorDataSupplier` ends its `switch` with `default -> new ExcelVendorDataSource()` (works today, but would silently route a future mode to Excel). Building blocks for a real Vendor API source exist: `VendorApiClient`, `PartyMasterWebApiClient`, `WebApiEndpoints.Party.VENDOR_CREATE/UPDATE/LIST/GET`. The other sub-ledger masters' API sources: `TODO(verify)`.

## 5c. Scenario naming
Scenario constants follow the kind / coverage-level grammar in [SCENARIO_NAMING_AND_COVERAGE_GUIDE](SCENARIO_NAMING_AND_COVERAGE_GUIDE.md) (UI mandatory, business mandatory, tab full, all fields, role/profile entitlement).

## 5b. Generated (fake) data
Generated values follow [FAKE_DATA_GUIDE](FAKE_DATA_GUIDE.md): `FakerUtils` / domain generators only, explicit not silent, valid and within limits, unique where needed, seeded and logged.

## 6. Not applicable / unknowns
Cleanup of created vouchers is not performed (framework data is consumed, not deleted); lifecycle in [TEST_DATA_LIFECYCLE.md](TEST_DATA_LIFECYCLE.md). Selection rules: [DATA_SELECTION_RULES.md](DATA_SELECTION_RULES.md). DB rules: [DATABASE_GUIDELINES.md](DATABASE_GUIDELINES.md).

## Source of Truth
`com.gsl.utils.dataprovider.*`, `com.gsl.testdata.UserPool`/`UserCredentialLoader`, `config/exceldata.properties`, `FrameworkConfig`, `SuiteDataLoader`.

## Status
Verified (class existence); descriptions from code reading.

## Last Reviewed
2026-11-20

## Known Gaps
- Vendor scenario-enum flow (`VendorFixtureFactory`, `VendorScenarioType`, `VendorTemplateLoader`, `SubLedgerLazyLoader`, `SubLedgerIdGenerator`) and `MergedProcVendorDataSupplier` (routes EXCEL/DB/API) are present on disk, uncommitted, not yet reviewed ([SUBLEDGER_REVIEW_AND_REVISED_PLAN](../modules/master/SUBLEDGER_REVIEW_AND_REVISED_PLAN.md)); not detailed in section 2. In DB mode `DbVendorDataSource` emits one placeholder per scenario and the vendor `slid` is `VN_<yyMMddHHmmss>_<rand4>` (`DB_VND_*` are test-case ids only); `DataClaims`/`DataAvailabilityGuard`/backfill are not used by the Vendor sources yet (Planned); `ApiVendorDataSource` still builds a literal DTO (`API_VND_<millis%100000>`). Excel mode calls `SubLedgerIdGenerator.resolveId` for `DYNAMIC` ids.
- Which Excel columns still hold UI label text (should migrate to enums) — TODO(verify).
- Config comment mentions `webapi1..3` users, unverified.
- `UserCredentialLoader` Javadoc refers to removed `UserType.API`.
