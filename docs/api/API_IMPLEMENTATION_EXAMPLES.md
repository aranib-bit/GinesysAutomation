# API Implementation Examples

Patterns, not copy-paste templates. Paths are under `src/main/java/com/gsl` unless noted. Missing patterns are marked explicitly.

## 1. Create (POST)
- Test: `src/test/java/com/tests/Finance/Operations/Vouchers/ApVoucherApiTest.java` (`FIN-AP-API-ADD-ADV-NOTDS`, `-ADV-TDS`, `-DOC-SEL`, `-DOC-FIFO`, `-DOC-REFFIFO`, `-ADD-NEG`); `GeneralVoucherApiTest` (`FIN-GV-API-ADD-COMBO`, `-ADD-MIXED`); `ArVoucherCreateApiTest` (`FIN-AR-API-ADD-DOC`, `-ADD-NEG`, REGRESSION).
- Chain: scenario type → `ApVoucherApiRequestMapper` → `ApVoucherRequestFactory` → `ApVoucherApiClient.createApVoucher` → `ApVoucherApiValidator` / schema check. Claims released in `finally` (`DocumentReservationRegistry`).
- Negative: `createApVoucherExpectFailure`, `createGeneralVoucherExpectFailure`, `createArVoucherExpectFailure`.

## 2. GET / lookups
`FinanceVoucherLookupClient` (doc schemes, cash/bank, sub-ledgers via `getAllPages`, reference-site, `fetchDocumentStatus`), `GeneralVoucherApiClient.listGeneralVouchers` (POST with JSON-string `filter`), `findByVoucherNumber`, `fetchRootView`.

## 3. Edit (PUT)
Implemented: `updateApVoucher`, `updateArVoucher`, `updateGeneralVoucher` (Unposted only).
**Missing:** no `@Test` calls any of them (only `GeneralVoucherApiClientUnitTest`). Edit is exercised through the UI; the API builds the fresh voucher (`ApiGeneralVoucherEditDataSource` in `utils/dataprovider/source/finance`).

## 4. Delete / Revert / Release
- AP: `ApVoucherLifecycleApiTest` (`FIN-AP-API-REVERT`, `FIN-AP-API-DELETE`), claims released in `@AfterMethod`.
- GV: `revert`/`release`/`delete` with `*OrThrow` variants; used by edit fixtures (`ApiGeneralVoucherEditFixtures`) and backfill.
- **Missing:** no AR revert test; no standalone Release test; no standalone Document Adjustment test.

## 5. Authentication
`ApiSessionFactory.createForWebApi()` / token reuse via `borrowBrowserSession`. PUBLICAPI: `PublicApiOAuth2Strategy` (auth only). **Missing:** any PUBLICAPI business endpoint.

## 6. Response validation and DB validation
`ApiResponseValidator`, `ApiAssert`, `ApiSchemaValidator` (AP only); DB validators under `validation/db/finance` (e.g. `GeneralVoucherDbValidator`, `ARVoucherDbValidator`); no-DB alternative `GeneralVoucherApiStateChecks`.

## 7. Release/action endpoints via k6
`api.bulk.*` provisioners (`DocumentAdjustmentBulk`, `VoucherBulkProvisioner` etc.) — not called by backfill yet per project history; `K6ContractTest` guards drift.

## What not to copy
Hardcoded ids/codes from tests, `fixture.*` `CHANGE_ME` values, the stub `GeneralVoucherApiBackfillStrategy` (throws `UnsupportedOperationException`), the replaced `PendingArDocumentBackfillStrategy`.

## Source of Truth
Test and client classes named above.

## Status
Partially Verified (paths located; test ids from exploration).

## Last Reviewed
2026-11-19

## Known Gaps
Items listed as **Missing** above; excerpts intentionally omitted — add focused code excerpts when expanding.
