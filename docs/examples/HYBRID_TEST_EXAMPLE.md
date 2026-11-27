# Hybrid Test Example - `EditGeneralVoucher`

**Source:** `src/test/java/com/tests/Finance/Operations/Vouchers/EditGeneralVoucher.java` (extends `WebTest`)

## Purpose
Edits an existing General Voucher through the UI. Test data comes from a DB or API data source that prepares (claims or creates) a voucher; validation is a before/after **DB snapshot diff** (`com.gsl.validation.snapshot`) or, when `db.available=no`, rootview reads through WebAPI. So one test combines data source (DB/API/Excel), UI actions, and DB/API validation.

## Test methods (real excerpt)
```java
@FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceGenVoucher",
        operation = AppOperation.MODIFY, features = AppFeature.AUDIT)
@TestCaseId("FIN-GV-EDIT-HEADER")
@Test(description = "Edit an existing General Voucher's document header (reference/remarks/date)",
        dataProvider = "FinanceGeneralVoucherData", dataProviderClass = MergedFinGeneralVoucherDataSupplier.class)
public void editGeneralVoucherHeader(UserCredential user, MergedFinanceGeneralVoucherData data) {
    runEditFlow(data, GeneralVoucherEditVariant.ScenarioType.HEADER_ONLY);
}
```
Siblings: `FIN-GV-EDIT-DETAIL` (detail line amount/reversal), `FIN-GV-EDIT-PAYMENT` (cheque instrument number). The supplier picks the edit data source from the **method name** (`editGeneralVoucherHeader`, ...).

## Flow highlights
- `runEditFlow` wraps the body in `try/finally { NoDbApiSession.closeQuietly(); }` (one shared API session when there is no DB).
- A data source that could not build the fixture keeps the row and fails it by name: `throw new AssertionError("[Fixture] " + data.getFixtureFailure())`.
- `noDb = !DbAvailability.isAvailable()`; `apiValidation = noDb && DbAvailability.noDbValidation() == NoDbValidation.API && ValidationSwitches.run(Area.API)`. `db.available=yes` keeps the original DB path unchanged.
- Step 0 "DB Pre-Check" (or "API Pre-Check") verifies the document exists and captures the **live** release status (`finvchmain` via `FinVchMainDao.findBySchemeDocno`, or rootview). The live status, not Excel, decides "unpost if posted".
- Snapshots: `new SnapshotService(new Aud2SnapshotDao())` takes before/after `VoucherSnapshot`s; `VoucherSnapshotValidator` diffs them against `ExpectedChangeSet` (`GeneralVoucherEditChangeSets`) and also checks the `aud2_*` audit tables.
- API audit checks: `GeneralVoucherApiAuditChecks`, `GeneralVoucherEditApiValidator`, `AuditApiReader`.
- UI actions use `GeneralVoucherListPage` (search/open via `DocumentSearchStrategy`, `VoucherEditEntryMethod`) and `GeneralVoucherAdd` (the same form as Create); post-save dialogs via `PostSaveDialogHandler`.

## Reusable patterns
- Hybrid = data source + UI + validation chosen by config, not by separate test classes.
- Use `DbAvailability`/`ValidationSwitches` so the same test works on `qaprod` (no DB).
- Capture live state before acting; compare before/after with a rule-driven diff instead of hand-written column asserts.
- Fixture failures are named, not swallowed.

## What not to copy
- The class Javadoc "pre-existing blocker" about `//TODO-` placeholder locators in `VoucherMainGridBase` (confirm against the live DOM before relying on them).
- The huge import list and long arrays-as-refs (`final X[] ref = new X[1]`); acceptable legacy for lambda capture, prefer a small context object (`VoucherSaveCtx`) in new code.
- Hardcoded sample voucher numbers in Excel `EditVoucherInfo`; replace per environment.

## Related
`docs/modules/finance/GENERAL_VOUCHER.md`, `docs/data/DATABASE_GUIDELINES.md`, [UI_TEST_EXAMPLE.md](UI_TEST_EXAMPLE.md), `docs/conventions/ui-validation-common-stage.md`. Memory notes: GV Edit snapshot engine, clear-filter fix, accounting-year-aware dates.

## Source of Truth
`EditGeneralVoucher.java` lines 1-209 (read 2026-11-19), `com.gsl.validation.snapshot.*`.

## Status
Partially Verified (rest of `runEditFlowBody` not read)

## Last Reviewed
2026-11-19

## Known Gaps
Steps after the pre-check (login, list search, edit, save, snapshot comparison) are summarised from architecture notes, not excerpted.
