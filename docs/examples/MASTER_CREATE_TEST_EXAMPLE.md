# Master Create Test Example (CreateVendor)

> **Status (2026-11-25 third review):** substantially remediated and live-verified for 3 of 17 Vendor scenarios, but not yet a full reference: message matchers still carry loose fallback phrases, the DB validator has residual gaps, and `SubLedgerDomainFiller` still names Vendor. Copy the structure, not the shortcuts: read [VENDOR_CREATE_REVIEW_FINDINGS](../review/VENDOR_CREATE_REVIEW_FINDINGS.md) and [test-quality-guardrails](../conventions/test-quality-guardrails.md) first.

Reference for a **master (Setup) create test**: what `CreateVendor` looks like now (re-read 2026-11-25), and the voucher reference pattern every new create/edit/delete flow follows (scenario enum + two BiPredicate layers + leveled DB validation + `StepExecutor` node tree). Patterns, not templates: never copy ids, data or environment assumptions.

> Part A is the code as re-read on 2026-11-20. The sub-ledger Phase 2 classes it uses (`SubLedgerScenarioType`, `VendorScenarioType`, `SubLedgerPredicateFactory`, `VendorFixtureFactory`, `VendorTemplateLoader`, `SubLedgerLiveDbRefs`, `SubLedgerLazyLoader`, `SubLedgerIdGenerator`, `SubLedgerDbValidator`, `SubLedgerDbContext`, `SubLedgerSaveFlowSteps`, `SubLedgerSaveCtx`, `SubLedgerExtentDescriptionLogger`) are **uncommitted**; another process was still editing them, and none of it has been run live. Part B uses real excerpts from the voucher equivalents. See [SUBLEDGER_REVIEW_AND_REVISED_PLAN.md](../modules/master/SUBLEDGER_REVIEW_AND_REVISED_PLAN.md) and [SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md](../modules/master/SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md).

## Part A - CreateVendor now

| Layer | Class (path under `src/`) |
|---|---|
| Test | `test/java/com/tests/Procurement/Setup/CreateVendor.java` (two methods) |
| Suite / profile | `testng-vendor.xml` (repo root), pom profile `vendor-create` (not yet in Jenkinsfile `allowedProfiles()` nor `docs/jenkins-profiles.md`) |
| Supplier | `main/java/com/gsl/utils/dataprovider/MergedProcVendorDataSupplier.java` (routes EXCEL / DB / API) |
| Data sources | `.../dataprovider/source/procurement/ExcelVendorDataSource.java`, `DbVendorDataSource.java`, `ApiVendorDataSource.java` |
| DTO | `main/java/com/gsl/testdata/dto/MergedProcurementVendorData.java` (implements `SubLedgerData`) |
| Scenario layer | `.../dataprovider/fixture/master/`: `SubLedgerScenarioType`, `VendorScenarioType`, `VendorFixtureFactory`, `VendorTemplateLoader`, `SubLedgerPredicateFactory`, `SubLedgerLiveDbRefs`, `SubLedgerIdGenerator`, `SubLedgerLazyLoader` |
| Flow | `main/java/com/gsl/flow/master/SubLedgerSaveFlowSteps.java`, `SubLedgerSaveCtx.java` |
| DB validation | `main/java/com/gsl/validation/db/master/SubLedgerDbValidator.java`, `SubLedgerDbContext.java` (+ `FinSlDao`, `FinSl`) |
| Reporting | `main/java/com/gsl/reports/SubLedgerExtentDescriptionLogger.java`, `DbGatheringExtentLogger` |
| Pages / labels | `VendorAdd`, `VendorListPage` (`pages/Procurement/Setup`) over the shared `pagecomponent/Common/subledger/**` components; `SubLedgerDomain.VENDOR` |
| Test harness / registries | `src/test/java/com/tests/Procurement/Setup/SubLedgerCreateTestSupport.java`, `flow/master/SubLedgerDomainFiller.java`, `validation/ui/master/SubLedgerUiSpecRegistry.java`, `fixture/master/SubLedgerNegativeValidation.java` |

### Test methods
`CreateVendor` has two methods, both on `MergedProcVendorDataSupplier`: `createVendor` (`@TestCaseId("PRC-VENDOR-ADD-POS")`, positive scenarios) and `createVendorNegativeBoundary` (`@TestCaseId("PRC-VENDOR-ADD-NEG")`, negative/boundary). Excerpt of `createVendor` (the other differs only in the default scenario, `NEG_BLANK_ID`, and its method name); the body is the shared `SubLedgerCreateTestSupport.executeVendorCreateTest` (login, navigate, open Add form, lazy-load, report logging, then the scenario's behaviour):
```java
@FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.PROCUREMENT,
        subModule = "Vendor", operation = AppOperation.ADD, features = { AppFeature.AUDIT })
@TestCaseId("PRC-VENDOR-ADD-POS")
@Test(description = "Create Vendor – Positive Scenarios (Mandatory, Full Procurement, TDS, GST)",
        dataProvider = "dataSupplier", dataProviderClass = MergedProcVendorDataSupplier.class)
public void createVendor(MergedProcurementVendorData data) {
    SubLedgerCreateTestSupport.executeVendorCreateTest(data, "createVendor", VendorScenarioType.POSITIVE_FULL_PROCUREMENT);
}
```
Login, navigation and open-form are `StepExecutor` steps. The fill / save / validation steps are inside the scenario's behaviour (`SubLedgerPredicateFactory` -> `SubLedgerSaveFlowSteps`). The old `VendorSaveFlowSteps` / `VendorDbValidator` were deleted as dead code.

### Supplier routing (`MergedProcVendorDataSupplier`)
```java
TestDataSource<MergedProcurementVendorData> loader = switch (sourceMode) {
    case DB -> new DbVendorDataSource();
    case API -> new ApiVendorDataSource();
    default -> new ExcelVendorDataSource();
};
```
`testdata.source` only says how data is gathered (EXCEL, DB or API, not Excel-only). `SkipException` and `UnsupportedOperationException` are rethrown; any other load failure is wrapped in a `RuntimeException` - there is no silent fallback to Excel (VR-16).

### Data sources
- `ExcelVendorDataSource`: joins the Header/General/Procurement/Sales/Finance sheets of `procVendorPath` (`Procurement/Setup/Vendor.xlsx`) by `TestCaseID` and expands `MasterTestData` rows. It calls `SubLedgerIdGenerator.resolveId(...)` on the vendor id (turns blank/`DYNAMIC` into a generated id).
- `DbVendorDataSource`: `load(method)` takes `VendorFixtureFactory.scenariosFor(method)` and emits one placeholder DTO per scenario (only the scenario constant and a `MasterTestData`). After login `SubLedgerLazyLoader.forVendorScenario` calls `loadFreshForScenario`, which fetches `SubLedgerLiveDbRefs` (`admcls` with `clstype='S'`, `fingl`, `admcmptax`, `fintradegrp`, `purtermmain`, ...) and `scenarioType.loadData(refs)`. The `slid` comes from `SubLedgerIdGenerator.generateVendorId()` = `VN_<yyMMddHHmmss>_<rand4>`; the `DB_VND_*` strings in `VendorTemplateLoader` are **test-case ids only**. `DataClaims`, `DataAvailabilityGuard` and backfill are **not used yet (Planned)**.
- `ApiVendorDataSource`: throws `UnsupportedOperationException` ("Vendor WebAPI data source is not yet implemented") from `load` and `loadFreshForScenario`; it does not fabricate data or call the API. The real API stack is `PartyMasterWebApiClient` / `VendorApiClient`.

### Scenario enum and selection
`VendorScenarioType implements SubLedgerScenarioType<MergedProcurementVendorData, VendorAdd, SubLedgerLiveDbRefs>`; each constant pairs a `VendorTemplateLoader::...` method with a behaviour supplier:
```java
POSITIVE_FULL_PROCUREMENT(VendorTemplateLoader::positiveFullProcurement,
        SubLedgerPredicateFactory.positiveCreateBehavior()),
NEG_BLANK_ID(VendorTemplateLoader::negBlankId,
        SubLedgerPredicateFactory.negativeFormValidationBehavior()),
```
`VendorFixtureFactory.SHOULD_RUN` has an explicit `case "createVendor"` (six `POSITIVE_*` scenarios) and `case "createVendorNegativeBoundary"` (`NEG_*`, `BOUND_*`, `INLINE_EMAIL_FORMAT`) and ends with **`default -> false`**. Only `ArVoucherFixtureFactory` has `default -> true`. Vendor has no `CoverageCatalog` row and no `SubLedgerExecutionGroup` yet.

### Behaviours (`SubLedgerPredicateFactory`)
Static methods returning `Supplier<BiPredicate<D, P>>`: `positiveCreateBehavior()` (fill header/General/domain tabs/Finance, `clickSave`, post-save dialogs (error dialog fails), verify save result (`ctx.saveConfirmed`), close, DB validation + snapshot soft steps, `finalizeAsserts`), `negativeFormValidationBehavior()` (fill, attempt save, read the dialog or invalid fields, assert the `SubLedgerNegativeValidation` contract, close with discard, DB non-persistence, `finalizeAsserts`) and `boundaryPassBehavior()` (same as positive).

### Flow and DB validation
`SubLedgerSaveFlowSteps` provides `fillHeader`, `fillGeneralTab`, `fillFinanceTab`, `clickSave`, `handlePostSaveDialogs`, `verifySaveResult`, `closeMasterWindow`, `databaseValidation`, `softStep` and `finalizeAsserts`; it still duplicates `softStep`/`finalizeAsserts` from `VoucherSaveFlowSteps` (no-duplication gap).

## Part B - Reference pattern (live for vouchers; Vendor equivalent per Part A)

Every new create/edit/delete flow uses four things. The excerpts below are real code from the AR/GV voucher flows; the sub-ledger equivalents are in Part A and are uncommitted.

### B1. Scenario enum (the test case) - `ArVoucherScenarioType`
`main/java/com/gsl/utils/dataprovider/fixture/finance/ArVoucherScenarioType.java`
```java
public enum ArVoucherScenarioType implements
        VoucherScenarioType<MergedFinanceArVoucherData, ArVoucherAdd, ArVoucherLiveDbRefs> {
    DOC_NO_ADJUSTMENT(
            ArVoucherTemplateLoader::docNoAdjustmentTemplate,
            ArVoucherPredicateFactory.POSITIVE_CREATE_BEHAVIOR),
    NEG_BLANK_CASHBANK(
            ArVoucherTemplateLoader::negBlankCashbankTemplate,
            ArVoucherPredicateFactory.NEGATIVE_FORM_VALIDATION_BEHAVIOR),
    ...
    private final Function<ArVoucherLiveDbRefs, MergedFinanceArVoucherData> templateLoader;
    private final Supplier<BiPredicate<MergedFinanceArVoucherData, ArVoucherAdd>> behaviorSupplier;
```
The constant is the test case. In DB mode there is no Excel row; in Excel mode the cell names the scenario. Common contract: `VoucherScenarioType<D,P,R>` (`loadData(R)`, `execute(D,P)`).

### B2. BiPredicate layer A - behaviour (`ArVoucherPredicateFactory`)
```java
// BiPredicate<MergedFinanceArVoucherData, ArVoucherAdd>:
//   left = test data from ArVoucherTemplateLoader, right = ArVoucherAdd page,
//   returns true when the voucher was saved (or the expected validation error was confirmed)
public final class ArVoucherPredicateFactory { ... POSITIVE_CREATE_BEHAVIOR ... }
```
Each constant is a `Supplier<BiPredicate>` so evaluation is lazy and parallel-safe.

### B3. BiPredicate layer B - selection (`ArVoucherFixtureFactory.SHOULD_RUN`)
`main/java/com/gsl/utils/dataprovider/fixture/ArVoucherFixtureFactory.java`
```java
private static final BiPredicate<ArVoucherScenarioType, String> SHOULD_RUN =
        (scenario, methodName) -> switch (methodName) {
            case "createArVoucher", "createArVoucherViaApi" ->
                    scenario == ArVoucherScenarioType.DOC_NO_ADJUSTMENT
                            || scenario == ArVoucherScenarioType.SELECT_DOCUMENT ...;
            case "createArVoucherNegativeBoundary", ... -> scenario == ArVoucherScenarioType.NEG_BLANK_CASHBANK ...;
            default -> true;   // catch-all: runs unlisted scenarios under every method
        };
public static List<ArVoucherScenarioType> scenariosFor(String testMethodName) { ... }
```
List every test method explicitly. `default -> true` exists only in `ArVoucherFixtureFactory`; `ApVoucherFixtureFactory`, `GeneralVoucherFixtureFactory` and `VendorFixtureFactory` end with `default -> false`. Each scenario also gets a `CoverageCatalog` row (`fixture/finance/CoverageCatalog.java`) and an execution-group tier (`ApVoucherExecutionGroup`, `ArVoucherExecutionGroup`, `GeneralVoucherExecutionGroup`).

### B4. Leveled DB validation - `GeneralVoucherDbValidator`
`main/java/com/gsl/validation/db/finance/GeneralVoucherDbValidator.java`
```java
public void validate(MergedFinanceGeneralVoucherData data, String voucherNo, LocalDateTime saveStartTime) {
    ActualResultsHolder holder = ActualResultsHolder.get();
    ExtentTest test = ExtentManager.getExtentTest();
    if (test != null) test.assignCategory("DB Validation");
    DatabaseLogger.validationStart("General Voucher DB Validation - [" + voucherNo + "]");
    SoftAssertions deferredLevel1 = new SoftAssertions();
    ReportLogger.db("-- Level 1 : finvchmain (Voucher Type: General Voucher) --");
    ...  // Level 2 finvchdet, Level 3 finpost, Level 4 fincosttag, then date consistency
    soft.assertAll();
    DatabaseLogger.checkPassed("Level 3(VMG-VDG)/4 - ...", ...);
```
Rules: hard assert only for existence / single-row fetch; everything else soft; `saveStartTime` captured before Save; `ActualResultsHolder` filled for the Actual Results tables; gated by `ValidationSwitches.run(Area.DB)` (`validation.db.enabled`, `report.validation.db.enabled`, `db.available`). Master tables relevant to `finsl` are listed in the sub-ledger plan (verified on clone-staging).

### B5. `StepExecutor` node tree
Soft steps (`main/java/com/gsl/flow/Finance/Operations/Common/VoucherSaveFlowSteps.java`):
```java
public static void softStep(VoucherSaveCtx ctx, String stepName, CombinedValidationError.Kind kind,
                            StepExecutor.StepAction action) {
    Throwable failure = StepExecutor.stepSoft(stepName, action);
    if (failure != null) { ... ctx.deferred.add(CombinedValidationError.areaFrom(kind, stepName, real)); }
}
```
`CombinedValidationError.Kind` is `{UI, DATABASE, SNAPSHOT, OTHER}`. `finalizeAsserts(ctx)` (step `Finalize save assertions`) is what finally throws.

Node order in `CreateGeneralVoucher` (reference): `Login to Application` -> `Test Data Gathering` / `API Test Data Gathering` -> `Open Finance -> General Voucher List` -> `Open Add Form` -> `Capture blank-form UI state` -> scenario fill steps -> `Click Save` -> `Handle Post-Save Dialogs` -> `Verify Save Result` -> `Close Voucher Page` -> `Database Validation` (soft) -> `Finalize save assertions` -> `Logout (deferred)`. Page-object methods are not auto-reported; steps are explicit in flow code.

### B6. UI validation (required for every new screen/test)
Voucher equivalent (real code). The Add page builds the stage lazily, one instance per page, so the blank-form snapshots survive to the after-fill call (`ApVoucherAdd.uiStage()`):
```java
public com.gsl.validation.ui.voucher.VoucherUiValidationStage uiStage() {
    if (uiStage == null) {
        uiStage = com.gsl.validation.ui.voucher.VoucherUiValidationStage.forSpec(
                new com.gsl.validation.ui.voucher.ApVoucherUiSpec(apVoucherDocumentInformation, apVoucherFooter, apVoucherSubLedgerInformation));
    }
    return uiStage;
}
```
The constructor sets the baseline scope (`UiStyleScope.set(VoucherDomain.AP);   // style baseline: Common + AP sheet`). Flow order in `CreateApVoucher` and `ApVoucherPredicateFactory`:
```java
StepExecutor.step("Open Add Form", () -> addRef[0] = listRef[0].clickAdd());
StepExecutor.step("Capture blank-form UI state", () ->
        addRef[0].validateUiContractBeforeFill(UiValidationLevel.CONTRACT, UiFieldState.EDITABLE, false));
...
page.beginFillUi(com.gsl.validation.ui.UiValidationLevel.CONTRACT);
StepExecutor.step("Fill Sub-Ledger Information", () -> { ... });
// UI validation of the REAL fill (soft - deferred, never stops Save / DB validation)
StepExecutor.step("UI Validation", () ->
        page.endFillUiDeferred(com.gsl.validation.ui.UiValidationLevel.CONTRACT));
```
`ApVoucherAdd.beginFillUi/endFillUiDeferred` call `uiStage().beginFill(level)` and `uiStage().endFill(level).finishDeferred()`; parked failures surface at `finalizeAsserts`.

**Pattern for a master (classes `SubLedgerUiSpec`, `SubLedgerUiSpecRegistry`, `SubLedgerUiValidationStage`, `SubLedgerMasterWindow.uiStage()` now exist as of 2026-11-24; DOM and baseline rows unverified live):** `SubLedgerMasterWindow` sets `UiStyleScope.set(SubLedgerDomain)` and exposes a lazy `uiStage()` returning `SubLedgerUiValidationStage.forSpec(spec)`; the behaviour predicate (`SubLedgerPredicateFactory.positiveCreateBehavior`, `CreateVendor`) then runs `Capture blank-form UI state` -> `uiStage().blankForm(CONTRACT, false).holdForFill()` after `Open Add Form`, a per-tab `tabFill(tab, Runnable, level)` around each tab fill, and the soft `UI Validation` step -> `uiStage().afterFill(CONTRACT).finishDeferred()` before `Click Save`. Expected values come from the `SubLedger` sheet of `Finance/UiStyleBaseline.xlsx`; a missing row is a visible SKIP. See [SUBLEDGER_UI_VALIDATION_PLAN.md](../modules/master/SUBLEDGER_UI_VALIDATION_PLAN.md).

### Applying it to a master
1. Add a constant to the domain `*ScenarioType` (Vendor: `VendorScenarioType`); add its template loader method (`VendorTemplateLoader`); reuse a behaviour from `SubLedgerPredicateFactory`.
2. Add it to a `case` of `SHOULD_RUN` in the domain `*FixtureFactory` (Vendor: `VendorFixtureFactory`, `default -> false`) and, still **Planned**, a `CoverageCatalog` row + a `SubLedgerExecutionGroup` tier.
3. Leveled validator (`SubLedgerDbValidator` in `validation/db/master`) is called through a soft step; make sure the behaviour ends with `finalizeAsserts` (the negative behaviour does not today).
4. Keep login/navigation/open-form wrapped in `StepExecutor.step` (as `CreateVendor` does); log Expected/Actual Results (`SubLedgerExtentDescriptionLogger` exists; `SubLedgerActualResultsHolder`/`SubLedgerActualResultsLogger`/`SubLedgerDomainReporter` exist (with hard-coded Level 2/3 rows); the recipe and caveats are Case C of [ACTUAL_RESULTS_GUIDE](../ai/ACTUAL_RESULTS_GUIDE.md)).
4a. Audit: masters now have it (soft `Database Snapshot Validation` with `SubLedgerCreateChangeSets`, Level 4 `aud2_finsl` check, `Audit State — Before Save`); see case D of [AUDIT_CHECK_GUIDE](../ai/AUDIT_CHECK_GUIDE.md). Not covered: API audit for masters. Not run live.
4b. DB validation levels: `SubLedgerDbValidator` prints the per-level banner, SQL block, data table and a summary box with computed ticks (retrofitted 2026-11-24); residual gaps are tracked in VR-03 (missing audit row only logged, Level 1 verdict on slid/slname/ext only, display fallbacks).
5. Add UI validation (B6): a `SubLedgerUiSpec` for the domain (register it in `SubLedgerUiSpecRegistry`), the stage hooked in flow order, `SubLedger` baseline rows (`TODO(verify)` whether present in every env copy).
6. Update the module doc, coverage matrix, validation checklist, suite XML, pom profile, Jenkins `allowedProfiles()`.

## Source of Truth
`CreateVendor`, `MergedProcVendorDataSupplier`, `Excel/Db/ApiVendorDataSource`, `VendorScenarioType`, `VendorFixtureFactory`, `SubLedgerPredicateFactory`, `SubLedgerIdGenerator`, `SubLedgerSaveFlowSteps`, `ArVoucherScenarioType`, `ArVoucherPredicateFactory`, `ArVoucherFixtureFactory`, `GeneralVoucherDbValidator`, `VoucherSaveFlowSteps`, `StepExecutor`, `CreateGeneralVoucher` (re-read 2026-11-20).

## Status
Part A re-checked against the working tree on 2026-11-25 (third review pass); the sub-ledger classes are uncommitted; live evidence: see the Status section of [VENDOR_CREATE_REVIEW_FINDINGS](../review/VENDOR_CREATE_REVIEW_FINDINGS.md). Part B excerpts are abridged real code.

## Last Reviewed
2026-11-25

## Known Gaps
`SubLedgerSaveFlowSteps` duplicates `softStep`/`finalizeAsserts`; (`negativeFormValidationBehavior()` now calls `finalizeAsserts`); `SubLedgerDbValidator` now prints per-level summary boxes, its Level 3 now compares resolved names (residuals: VR-03).1c). Vendor has no `CoverageCatalog` row and no `SubLedgerExecutionGroup`. `DataClaims`/`DataAvailabilityGuard`/backfill are not used by the Vendor sources. `SubLedgerActualResultsLogger`/`SubLedgerDomainReporter` now exist but render hard-coded Level 2/3 and UI rows (`VoucherExtentDescriptionLogger` is the voucher analogue). Master UI validation (B6) classes now exist (`SubLedgerUiSpec`, `SubLedgerUiValidationStage`), not run live. `ApiVendorDataSource` does not call the API yet.
