# UI Test Example - `CreateGeneralVoucher`

**Source:** `src/test/java/com/tests/Finance/Operations/Vouchers/CreateGeneralVoucher.java` (package `com.tests.Finance.Operations.Vouchers`)

## Purpose
Positive-path UI creation of a General Voucher in two methods with distinct `@TestCaseId`s: `FIN-GV-ADD-COMBO` (ledger-type combination matrix) and `FIN-GV-ADD-MIXED` (one voucher mixing ledger types). The test class stays **declarative**; fill/save/verify/DB-validate/logout live in the scenario behaviour (`GeneralVoucherPredicateFactory.POSITIVE_CREATE_BEHAVIOR`, invoked via `GeneralVoucherScenarioType.execute`).

## Structure (real excerpt, trimmed)
```java
@ApiFlow(FinanceApiPattern.GENERAL_VOUCHER)
public class CreateGeneralVoucher extends WebTest {

    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE,
            subModule = "FinanceGenVoucher", operation = AppOperation.ADD)
    @TestCaseId("FIN-GV-ADD-COMBO")
    @Test(description = "Create General Voucher – ledger-type combination matrix",
            dataProvider = "FinanceGeneralVoucherData",
            dataProviderClass = MergedFinGeneralVoucherDataSupplier.class)
    public void createGeneralVoucher(UserCredential user, MergedFinanceGeneralVoucherData data) {
        runVoucherCreationFlow(data,
                d -> GeneralVoucherLazyLoader.forScenario(d, "createGeneralVoucher"));
    }
```
Flow inside `runVoucherCreationFlow`, every unit wrapped in `StepExecutor.step(name, ...)`:
1. `"Login to Application"` - `SessionManager.ensureLoggedIn(DriverManager.getCurrentUser())` (reuses the pooled session; never log in or out directly).
2. Lazy data load (after login, because some DB-source lookups run an XHR in the browser page context): if the row is a placeholder (empty `expenseIncomeDetailList`), resolve it in a `"Test Data Gathering"` / `"API Test Data Gathering"` step.
3. Report setup: `DbGatheringExtentLogger.log(data)`, `GeneralVoucherExtentDescriptionLogger.log(data)`, `ActualResultsHolder.get().setVoucherType("GV")`.
4. `"Open Finance → General Voucher List"`: `NavigationUtils.navigateToFinanceSideMenu(home, MainMenuType.OPERATIONS, OperationsMenuType.CATEGORY, GeneralVoucherListPage.class)`.
5. `"Open Add Form"`: `listPage.clickAdd()` returns `GeneralVoucherAdd`.
6. `"Capture blank-form UI state"`: `addPage.validateUiContractBeforeFill(UiValidationLevel.CONTRACT, UiFieldState.EDITABLE, false)` (deferred soft UI validation).
7. `testData.getScenarioType().execute(testData, addPage)`; on failure `UiFailureCollector.combineWithPending(e)` so deferred UI failures are not lost; then `UiFailureCollector.assertNoPending()` and `Assert.assertTrue(ok, ...)`.

## Classes it depends on / calls
`WebTest` (session borrow in `@BeforeMethod`), `UserCredential`, `MergedFinanceGeneralVoucherData`, `MergedFinGeneralVoucherDataSupplier` (`@DataSupplier` "FinanceGeneralVoucherData"), `GeneralVoucherLazyLoader`, `GeneralVoucherListPage`/`GeneralVoucherAdd` (list base `VoucherListPageBase`), `NavigationUtils`, `StepExecutor`, `ReportLogger`, `UiFailureCollector`.

## Reusable patterns
- Annotation trio: `@FrameworkAnnotation` + `@TestCaseId` + `@Test(dataProvider, dataProviderClass)`.
- Test data via a supplier keyed by `testdata.source`; test method name selects the data source.
- Business logic in the scenario enum's behaviour, not in the test.
- Deferred UI validation reported at "Finalize save assertions", after Save and DB validation.
- Per-row GL-type branching lives in `GeneralVoucherExpenseIncomeDetail.fillExpenseIncomeRows`, not in the test.

## What not to copy
- The fully-qualified inline imports (`com.gsl.driver.SessionManager`) - use normal imports in new code.
- The `UserCredential user` parameter is only the data provider's contract; get the session user from `DriverManager.getCurrentUser()`.
- Long root-cause comments citing run ids; keep new comments short and tagged per `docs/conventions/comment-tags.md`.
- `subModule = "FinanceGenVoucher"` is a module-specific string - use the right one for your module.

## Related
[HYBRID_TEST_EXAMPLE.md](HYBRID_TEST_EXAMPLE.md), [NEW_PAGE_IMPLEMENTATION_EXAMPLE.md](NEW_PAGE_IMPLEMENTATION_EXAMPLE.md), `docs/ui/UI_AUTOMATION_ARCHITECTURE.md`, `docs/modules/finance/GENERAL_VOUCHER.md`.

## Source of Truth
`CreateGeneralVoucher.java` lines 1-198 (read 2026-11-19).

## Status
Verified

## Last Reviewed
2026-11-19

## Known Gaps
Scenario behaviour (`GeneralVoucherPredicateFactory`) not excerpted here.
