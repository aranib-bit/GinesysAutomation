# Naming Conventions (what to name each artefact in a new test)

Derived by reading the AP/AR/GV voucher code (reference style) and the master/Vendor code on 2026-11-24. `B` = `src/main/java/com/gsl`, `T` = `src/test/java/com/tests`. Where existing code is inconsistent the table says which form to **use for new code** and flags the other as "do not copy". Linked from [NEW_TEST_FROM_SCRATCH_GUIDE](../ai/NEW_TEST_FROM_SCRATCH_GUIDE.md); expected message and label enums: [ENUM_AND_LABEL_STANDARDS](../ui/ENUM_AND_LABEL_STANDARDS.md).

Rule of thumb: copy the **voucher** name shape, replace `<X>Voucher` with `<Entity>`, keep the package the voucher uses for that layer, and never create a second class with an existing simple name in another package.

## Tests, ids, suites
| Artefact | Use | Examples | Notes |
|---|---|---|---|
| Test class | `Create\|Edit\|Delete\|Revert<Entity>`; UI validation `<Entity>UiValidation`; API `<Entity>ApiTest`. Package `com.tests.<Module>.<Area>` mirroring the menu | `CreateApVoucher`, `EditArVoucher` (T/Finance/Operations/Vouchers), `CreateVendor` (T/Procurement/Setup) | `ArVoucherApiTest` lives in T/API but `ApVoucherApiTest` in Vouchers/: put new API tests next to their module |
| Test method | lowerCamel verb phrase | `createApVoucherAdvancePayment`, `createVendorNegativeBoundary` | method name is also the key `SHOULD_RUN` and the data source switch on - keep it stable |
| `@TestCaseId` | `<MOD>-<ENTITY>-<OP>[-VARIANT]`, MOD = `FIN`, `PRC`, `SLS`; vouchers use semantic variants (`FIN-AP-ADD-ADV`, `FIN-AP-ADD-DOC-MISMATCH`, `FIN-AP-API-ADD-ADV-TDS`) | `FIN-GV-ADD-COMBO`, `PRC-VENDOR-ADD-POS` | masters end `-POS`/`-NEG`; prefer a semantic variant. `SLS-CUSTOMER-` vs `SLS-CHAN-`: do not abbreviate entities unevenly |
| Unit tests (offline) | `*UnitTest` (also `*WireTest`, `*ApiTest`), T/API; T/Validation uses `*Test` | `ApVoucherCreateRequestJsonUnitTest`, `VoucherQueryWireTest` | no `*Probe` for committed tests |
| TestNG suite file (repo root) | `testng-<module>-<scope>.xml`, kebab-case | `testng-ap-mandatory.xml`, `testng-gv-api.xml`, `testng-vendor.xml` | existing mix (`testng-apvoucher.xml` vs `testng-ap-ui.xml`): new files use the short module code (`ap`, `ar`, `gv`) |
| Maven profile id | kebab-case, same stem as the suite | `ap-mandatory`, `ar-api`, `vendor-create` | do not add `apvoucher`/`general-voucher` style ids; `gv-*` is the current form |

## Scenario / data layer
| Artefact | Pattern, package | Examples | Notes |
|---|---|---|---|
| Scenario enum | `<Entity>[Edit]ScenarioType`, B/utils/dataprovider/fixture/finance (vouchers) or fixture/master (masters); constants UPPER_SNAKE (`POSITIVE_*`, `NEG_*`, `BOUND_*`) | `ApVoucherScenarioType`, `VendorScenarioType` | API ones: `<X>ApiScenarioType` in B/api/fixture/<module> |
| Template loader | `<Entity>TemplateLoader`, same package as the scenario enum | `ArVoucherTemplateLoader`, `VendorTemplateLoader` | one static method per scenario |
| Behaviour predicates | `<Entity>[Edit]PredicateFactory`, same package | `ApVoucherPredicateFactory`, `SubLedgerPredicateFactory` | masters share one factory today: generic code must not name a domain (guardrail G12) |
| Selection | `<Entity>FixtureFactory` with `private static final BiPredicate<Scenario,String> SHOULD_RUN`, B/utils/dataprovider/fixture | `ApVoucherFixtureFactory`, `VendorFixtureFactory` | add a `case` per test method; vouchers' factories sit in `fixture/`, not `fixture/finance/` |
| Execution group / catalog | `<Entity>ExecutionGroup`, `CoverageCatalog` (fixture/finance) | `ApVoucherExecutionGroup` | |
| Live DB refs | `<Entity>LiveDbRefs` (inverted `LiveGvDbRefs` exists: do not copy) | `ApVoucherLiveDbRefs`, `SubLedgerLiveDbRefs` | |
| Data sources | `Excel\|Db\|Api<Entity>[Edit\|Delete\|Revert]DataSource`, B/utils/dataprovider/source/<module> | `DbApVoucherDataSource`, `ExcelVendorDataSource` | module folders: `finance`, `procurement`, `sales` |
| Lazy loader | `<Entity>LazyLoader` in source/<module>; shared `LazyLoaders` | `ApVoucherLazyLoader` | `SubLedgerLazyLoader` sits in fixture/master: do not copy the location |
| DataSupplier class | `MergedFin<X>VoucherDataSupplier` / `Merged<Module><Entity>DataSupplier`, B/utils/dataprovider | `MergedFinApVoucherDataSupplier`, `MergedProcVendorDataSupplier` | `@DataSupplier(name=...)` = `Finance<X>VoucherData` for vouchers; generic `"dataSupplier"` for masters: name it after the entity (`vendorDataSupplier`, like `customerDataSupplier`) |
| Merged DTO | `Merged<Module><Entity>Data`, B/testdata/dto | `MergedFinanceApVoucherData`, `MergedProcurementVendorData`, `MergedSalesCustomerData` | supplier abbreviates (`Fin`, `Proc`), DTO spells the module out - keep that pairing |
| Row / tab POJOs | per-sheet POJOs under B/testdata/<Module>/<Area>/<Entity>/; names match Excel sheets (`DocumentInformation`, `SubLedgerInformation`, `VendorFinanceSettings`) | `VendorHeaderInformation` | `@Sheet(name=...)`/`@Column(name=...)`; legacy single-sheet `<Entity>Row` only for simple screens |
| Excel workbook | `env/<env>/data/<Module>/[<Area>/]<Entity>.xlsx`; sheet names = tab POJO names | `Finance/ApVoucher.xlsx`, `Procurement/Setup/Vendor.xlsx` | edit-type sheets carry the entity prefix (`ApEditVoucherInfo`); GV's `EditVoucherInfo` lacks it: use the prefix |

## DB, validation, reporting
| Artefact | Pattern, package | Examples | Notes |
|---|---|---|---|
| DAO / model | `Fin<Table>Dao` (B/database/dao/<module>), model `Fin<Table>` (B/model/<module>); table name in PascalCase after the module prefix | `FinVchMainDao`, `FinSl` | do not create a second DAO with an existing simple name (`InvGrpDao` exists twice) |
| DB validator / context | `<Entity>DbValidator`, `<Entity>DbContext`, B/validation/db/<module> | `GeneralVoucherDbValidator`, `SubLedgerDbContext` | `APVoucherDbValidator` (caps) vs `ApVoucherDbContext`: use `Ap`/`Ar` camel-case in new classes |
| Snapshot change sets | `<Entity><Create\|Edit\|Delete\|Revert>ChangeSets`, B/validation/snapshot/<module>; `*PersistenceMapFactory` | `GeneralVoucherCreateChangeSets`, `SubLedgerCreateChangeSets` | |
| Extent description logger | `<Entity>ExtentDescriptionLogger` (B/reports) | `ApVoucherExtentDescriptionLogger` | |
| Actual results | `ActualResultsHolder` + `FinanceDomainReporter` (vouchers); masters: `<Domain>ActualResultsHolder`/`Logger`/`DomainReporter` (B/reports/master) registered via `DomainReporterRegistry` | `SubLedgerActualResultsHolder` | [ACTUAL_RESULTS_GUIDE](../ai/ACTUAL_RESULTS_GUIDE.md) |
| UI spec / stage | `<Entity>UiSpec`, `<Domain>UiValidationStage`, B/validation/ui/<voucher\|master> | `ApVoucherUiSpec`, `VendorUiSpec` | |
| Expected message enum | `<Domain>NegativeValidation` shape of `NegativeValidation` (exact text, `expectedMessage()`), next to the scenario enum | `NegativeValidation` | `SubLedgerNegativeValidation` has exact primary text but loose fallback phrases: do not copy the fallbacks (VR-17) |

## UI layer
| Artefact | Pattern, package | Examples | Notes |
|---|---|---|---|
| Pages | `<Entity>ListPage`, `<Entity>Add` in B/pages/<Module>/<Area> | `ApVoucherAdd`, `VendorAdd` | one `VendorListPage` only: a stale copy under pages/pagecomponent/Procurement/Setup also exists - do not use or recreate |
| Tab / panel components | B/pages/pagecomponent/<Module>/<Area>/..., class `<Entity><Tab>` or `<Domain><Tab>Panel` | `APVoucherMainGrid`, `SubLedgerFinanceTab` | folder/tab prefix `APVoucher`/`ARVoucher` (caps) vs page `ApVoucher`: follow the folder you are in |
| Label / button enums | `<Entity><Purpose>Label`, `<Entity>ButtonLabel`; constants UPPER_SNAKE; value = exact rendered text | `PaymentInfoLabel`, `SubLedgerGridButtonLabel` | [ENUM_AND_LABEL_STANDARDS](../ui/ENUM_AND_LABEL_STANDARDS.md) |
| Menu enums | `MainMenuType`, `OperationsMenuType`, `SetupMenuType` per module under pages/enums/<Module> | `pages/enums/Procurement/Setup/SetupMenuType` | same simple names repeat per module (import carefully) |
| Flow steps | `<Entity>SaveFlowSteps`, `<Entity>EditFlowSteps`, B/flow/<Module>/... | `VoucherSaveFlowSteps`, `SubLedgerSaveFlowSteps` | |

Proposed (not yet in code; see [PAGE_COMPONENT_OBJECT_GUIDE](../ui/PAGE_COMPONENT_OBJECT_GUIDE.md) section 6): `<Master><Section>Extension` (master-specific extension panel), `Labeled<Control>` and `ExtJsGrid` (generic controls, package `pages/pagecomponent/Common/controls`), `<Section>Field implements FormField`, `SubLedgerLayout`. Add rows here when the first one is implemented.

## API layer
`WebApiEndpoints` (B/api/webapi); client `<Entity>ApiClient` (B/api/client); factory `<Entity>RequestFactory` (B/api/webapi/factory); POJOs `<Entity>{CreateRequest,CreateResponse,DetailLine}` in B/api/model/<entity>; query POJOs `*Query` under B/api/webapi/model/request/<module>. Standard: [api-pojo-standard.md](api-pojo-standard.md). Do not add a second request/response pair elsewhere (`model/finance/api/ArVoucherApi*` duplicates `api/model/arvoucher`).

## Known inconsistencies (do not copy; do not "fix" without an impact analysis)
1. `Merged<Module><Entity>Data` (masters) vs `MergedFinance<X>VoucherData` (vouchers); supplier names abbreviate the module (`Fin`, `Proc`).
2. `SubLedgerNegativeValidation` (exact primary text plus loose fallback phrases) vs `NegativeValidation` (exact text only).
3. `Ap`/`Ar` vs `AP`/`AR` casing across layers (`ApVoucherDbContext` vs `APVoucherDbValidator`, folders `APVoucher`).
4. Duplicate simple names: `VendorListPage` (stale stub in pages/pagecomponent/Procurement/Setup), `InvGrpDao`, `MergedReceiptData`, per-module `MainMenuType`/`OperationsMenuType`.
5. Placement drift: voucher fixture factories/live refs in `fixture/`, other fixture classes in `fixture/finance/`; `SubLedgerLazyLoader` in `fixture/master` instead of `source/<module>`; `LiveGvDbRefs` inverted name.
6. Test-case ids and `@DataSupplier` names: masters use `-POS`/`-NEG` and a generic supplier name.
7. Suite/profile names: `testng-apvoucher.xml` vs `testng-ap-ui.xml`; profiles `apvoucher`, `general-voucher` beside `gv-*`.

## Source of Truth
Voucher classes under B/utils/dataprovider/fixture, B/validation, B/pages, B/api; master classes under fixture/master and `SubLedger*`; `docs/execution/TESTNG_SUITE_GUIDE.md`; `pom.xml` profiles.

## Status
Partially Verified: built from a read-only scan of class names/packages on 2026-11-24 (18 representative class paths spot-checked to exist); Excel sheet names read from one environment (feature-01); not every class was opened.

## Last Reviewed
2026-11-24

## Known Gaps
No automated naming check. Excel sheet naming for other environments and the `Combinations` classes' naming were not read.
