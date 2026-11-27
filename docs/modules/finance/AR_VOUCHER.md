# AR Voucher Automation Knowledge

## 1. Feature Overview
Accounts Receivable voucher: receipt from a customer/sub-ledger, adjustable against pending documents. Menu `FinanceARVoucher`; rootview `arvouchers`.

## 2. Business Purpose
Record receipts and adjust them against pending AR-side documents.

## 3. UI Navigation
`NavigationUtils.navigateToFinanceSideMenu(...)` to the AR list page, then Add (`ArVoucherAdd`).

## 4. API Endpoints
`POST /vouchers/ar` create, `PUT` update, `/revert`, `/release`, `DELETE`, `/DocumentAdjustments/arvoucher`, `/DocumentAdjustments/ar/reference`. Client `ArVoucherApiClient extends FinanceVoucherLookupClient`.

## 5. Existing Automation Coverage
[FINANCE_TEST_COVERAGE.md](FINANCE_TEST_COVERAGE.md).

## 6. UI Architecture Used
`ArVoucherAdd` (`uiStage()`), AR list page on `VoucherListPageBase`, `ArPaymentInformationPopup`, `SelectDocumentPopup`, `VoucherUiValidationStage` with `ArVoucherUiSpec`.

## 7. API Architecture Used
`ArVoucherApiClient`, `ArVoucherApiRequestMapper`, `ArVoucherApiValidator`; `ArVoucherApiScenarioType` fixtures (e.g. `CREATE_AR_VOUCHER_POSITIVE`) used by `ArVoucherApiTest` (`com.tests.API.ArVoucherApiTest`, endpoint-scenario tests; `ArVoucherCreateApiTest` under `Finance/Operations/Vouchers` is the voucher-create API test). List page `ArVoucherListPage`.

## 8. Test Data Requirements
Customer-classified sub-ledger, cash/bank ledger, open doc scheme (`AR AP Test` when exhausted), pending documents `debit_credit='D'` (backfilled by `ApVoucherArBackfillStrategy`: an AP Voucher posted on account, approved if the workflow is on). Excel `Finance/ArVoucher.xlsx` sheets `DocumentInformation`, `SubLedgerInformation` (`Amount(Cr)`, `AdjustmentType`, `PaymentSelection`), `PaymentInformation`, `SelectDocument`, `ReferenceSitewiseFIFOsetoff`. No Revert/Delete/Edit sheets.

## 9. Business Rules
AR Voucher can be raised against a sub-ledger of any classification and creates `debit_credit='C'` documents when posted. Adjustment: Select Document, FIFO, Reference-Site-wise FIFO.

## 10. Transaction Lifecycle
[TRANSACTION_LIFECYCLE.md](../../domain/TRANSACTION_LIFECYCLE.md).

## 11. Supported Operations
UI: Create, Edit, Delete. API: Create. No Revert test.

## 12. Supported Scenario Combinations
`ArVoucherScenarioType`: `DOC_NO_ADJUSTMENT`, `SELECT_DOCUMENT`, `FIFO_SETOFF`, `REFERENCE_SITEWISE_FIFO`, `NEG_BLANK_CASHBANK`, `NEG_BLANK_SUBLEDGER`, `NEG_BLANK_MANDATORY_REFERENCE`, `NEG_DOC_SCHEME_EXHAUSTED`, `BOUND_AMOUNT_MIN_VALID`, `BOUND_AMOUNT_MIN_INVALID`; `SelectDocumentCombinations`. Gate `arv.group` (MANDATORY, REGRESSION_PHASE1/2/3).

## 13. Validation Rules
UI contract stage, message boxes, adjustment totals.

## 14. Database Validation
`ARVoucherDbValidator`, `FinTagValidator`, `AdjustmentTotalsValidator`, `AdjAmtCascadeValidator`.

## 15. Existing Test Classes
`CreateArVoucher` (`FIN-AR-ADD-DOC`, `-NEG`), `EditArVoucher` (`FIN-AR-EDIT`), `DeleteArVoucher` (`FIN-AR-DELETE`), `ArVoucherCreateApiTest` (`FIN-AR-API-ADD-DOC`, `-NEG`, REGRESSION), `ArVoucherUiValidation` (`FIN-AR-UI-ADD`, `-EDIT`).

## 16. Existing UI Classes
Section 6.

## 17. Existing API Classes
Section 7.

## 18. Existing Data Sources
`ExcelArVoucherDataSource`, `DbArVoucherDataSource`, `DbArVoucherEditDataSource`, `DbArVoucherDeleteDataSource`, `ApiArVoucherDataSource`, `ApiArVoucherLifecycleDataSource`; supplier `MergedFinArVoucherDataSupplier`.

## 19. Known Limitations
No AR Revert test class; `PendingArDocumentBackfillStrategy` (Item to GRC to DC) is retained but replaced for AR.

## 20. Missing Coverage
AR Revert, Release, API edit, API revert/delete via standalone tests.

## 21. Extension Guidelines
Same as AP: scenario enum entries, shared flow steps, atomic document claims.

## 22. Regression Impact
Shared bases affect GV/AP. Profiles `ar-mandatory`, `ar-ap-mandatory`, `ar-regression-phase1..3`, `ar-ui`, `ar-api`.

## Known pitfalls
- AR skips from AP vouchers stuck unposted (approval); approval backfill wire-in built, not run live: Needs Review.
- Direct logout calls caused pool starvation; use `SessionManager`.
- AR parity fix for accounting-year-aware dates applied with GV.
- `docs/conventions/api-schema-contract-phase0.md` section 8 is stale: it says AR/GV have no API run-mode tests.

## Source of Truth
Test classes in section 15, `ArVoucherScenarioType`, `ArVoucherApiClient`.

## Status
Partially Verified

See also: [EDIT_RULES](EDIT_RULES.md) - AR Edit claims skip closed periods and bank-reconciled vouchers through the central rules; `EditArVoucher` runs with profile `ar-edit` (`testng-ar-edit.xml`, DB mode); attachment tests `createArVoucherAttachment` / `editArVoucherAttachment` (tag `AppFeature.ATTACHMENT`, suite `testng-attachment.xml`): [ATTACHMENT_FRAMEWORK_GUIDE](ATTACHMENT_FRAMEWORK_GUIDE.md).

## Last Reviewed
2026-11-19

## Known Gaps
AR list/add class names, `ArVoucherApiTest` existence, and execution-group counts not re-verified.
