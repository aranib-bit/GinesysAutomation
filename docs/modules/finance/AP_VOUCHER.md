# AP Voucher Automation Knowledge

## 1. Feature Overview
Accounts Payable voucher: payment to a vendor/sub-ledger, either as an advance (On Account) or against documents. Menu `FinanceAPVoucher`; rootview `apvouchers`.

## 2. Business Purpose
Pay vendors, optionally deducting TDS, and adjust payments against pending documents.

## 3. UI Navigation
`NavigationUtils.navigateToFinanceSideMenu(home, MainMenuType.OPERATIONS, OperationsMenuType.<AP entry>, <AP list page class>)` to `ApVoucherListPage`, then Add (`ApVoucherAdd`), both in `com.gsl.pages.Finance.Operations`.

## 4. API Endpoints
`POST /vouchers/ap` create, `PUT` update, `/vouchers/ap/revert`, `/release`, `DELETE`, `/tdssection/tdsname`, `/DocumentAdjustments/apvoucher` (pending docs), `/DocumentAdjustments/ap/reference` (reference-site pending). Client `ApVoucherApiClient extends FinanceVoucherLookupClient`.

## 5. Existing Automation Coverage
Section 15; [FINANCE_TEST_COVERAGE.md](FINANCE_TEST_COVERAGE.md).

## 6. UI Architecture Used
`ApVoucherAdd` (exposes `uiStage()`), list page on `VoucherListPageBase`, `ApPaymentInformationPopup`, `SelectDocumentPopup`, `ReferenceSiteWiseFIFOPopup`, `AdjustmentEntry`, `VoucherUiValidationStage` with `ApVoucherUiSpec`.

## 7. API Architecture Used
`ApVoucherApiClient`, `ApVoucherRequestFactory`, `ApVoucherApiRequestMapper`, `ApVoucherApiValidator`, `ApVoucherDataSetup`; scenarios `ADVANCE_NO_TDS`, `ADVANCE_TDS`, `DOC_SELECT`, FIFO, reference-site FIFO, refusals.

## 8. Test Data Requirements
Non-extinct vendor (TDS-applicable only for TDS scenarios), cash/bank ledger, doc scheme with numbers left, pending documents for document-payment scenarios (backfilled by `PendingApDocumentBackfillStrategy` via Service Invoice Adhoc with `saveAndRelease=true`, or `ArVoucherApBackfillStrategy` for non-Supplier classes), TDS vendor via `TdsVendorBackfillStrategy`. Excel `Finance/ApVoucher.xlsx` sheets: `DocumentInformation` (has `On Account`), `SubLedgerInformation` (`AdjustmentType`, `Deduct TDS`), `PaymentInformation`, `SelectDocument`, `ReferenceSitewiseFIFOsetoff`, `TDS&NetPayable`, `ApRevertVoucherInfo`, `ApDeleteVoucherInfo`, `ApEditVoucherInfo`.

## 9. Business Rules
- `onAccount=true` is an advance: `apVoucherAdjustmentDetail=null`. `onAccount=false` needs an adjustment array (`docCode`, `documentType`, `actualAmount`, `adjustedAmount`); otherwise the server refuses.
- Adjustment methods: Select Document, FIFO set-off, Reference-Site-wise FIFO set-off (Excel value "Reference Site wise FIFO set-off").
- TDS: see [ERP_BUSINESS_RULES.md](../../domain/ERP_BUSINESS_RULES.md) section 9.
- Date field disabled on edit (`FIN-AP-EDIT-DATE-DISABLED`).
- Boundary amount minimum 0.01.

## 10. Transaction Lifecycle
[TRANSACTION_LIFECYCLE.md](../../domain/TRANSACTION_LIFECYCLE.md). Approval workflow may hold the voucher unposted ([APPROVAL_WORKFLOW.md](APPROVAL_WORKFLOW.md)).

## 11. Supported Operations
Create, Edit, Revert, Delete via UI; Create, Revert, Delete via API.

## 12. Supported Scenario Combinations
`ApVoucherScenarioType`: advance (`ADVANCE_NO_TDS`, `ADVANCE_WITH_TDS`, `ADVANCE_WITH_TDS_NO_NATURE`, `ADVANCE_WITH_TDS_SINGLE_NATURE`, `ADVANCE_MULTI_SL_WITH_PAYMENT`); document (`DOC_NO_ADJUSTMENT`, `DOC_SELECT_DOCUMENT`, `DOC_FIFO`, `DOC_REFERENCE_SITEWISE_FIFO`, `DOC_PARTIAL_*`, `DOC_AMOUNT_OVER_PENDING_NEGATIVE`); negative/boundary (`NEG_BLANK_CASHBANK` (+`_ADD_ROW`, `_RECOVER`), `NEG_BLANK_SUBLEDGER` (+`_RECOVER`), `NEG_EXTINCT_VENDOR_NOT_OFFERED`, `NEG_DOC_SCHEME_EXHAUSTED`, `BLANK_REFERENCE_ALLOWED`, `BOUND_AMOUNT_MIN_VALID/INVALID`, `DOC_AMOUNT_NOT_ADJUSTED_INVALID`, `DOC_AMOUNT_READ_ONLY`). Edit: `ApVoucherEditScenarioType` (`HEADER_ONLY`, `DETAIL_AMOUNT_ADVANCE`, `DETAIL_AMOUNT_DOCUMENT`, `DETAIL_PAYMENT_INFO`, `DETAIL_MULTI_DOC_RESTORE`, `DETAIL_AMOUNT_DOC_DECREASE_UPDATE_PAYMENT`, `..._ADJUST_MORE`, `DETAIL_AMOUNT_DOC_INCREASE_WITHIN_PENDING`, `DETAIL_AMOUNT_DOC_OVER_PENDING_NEGATIVE`). Groups (`ApVoucherExecutionGroup`): MANDATORY about 7, PHASE1 about 23, PHASE2 30+, PHASE3 3 (counts approximate, TODO(verify)).

## 13. Validation Rules
UI contract stage; message box handling (`PostSaveDialogHandler`); Update-payment / Adjust-more popup on amount mismatch (`AdjustmentFlowSteps`, `AdjustmentMismatchAction`); API schema validation (only AP covered).

## 14. Database Validation
AP DB validators incl. `FinTagApValidator`, `AdjustmentTotalsValidator`, `AdjAmtCascadeValidator`, `FinPostValidator`.

## 15. Existing Test Classes
`CreateApVoucher` (`FIN-AP-ADD-ADV`, `-DOC`, `-DOC-MISMATCH`, `-NEG`), `EditApVoucher` (`FIN-AP-EDIT-HEADER`, `-DETAIL-LINE`, `-PAYMENT-INFO`, `-DATE-DISABLED`), `RevertApVoucher` (`FIN-AP-REVERT`), `DeleteApVoucher` (`FIN-AP-DELETE`), `ApVoucherApiTest` (`FIN-AP-API-ADD-ADV-NOTDS`, `-ADV-TDS`, `-DOC-SEL`, `-DOC-FIFO`, `-DOC-REFFIFO`, `-ADD-NEG`), `ApVoucherLifecycleApiTest` (`FIN-AP-API-REVERT`, `-DELETE`), `ApVoucherUiValidation` (`FIN-AP-UI-ADD`, `-EDIT`).

## 16. Existing UI Classes
Section 6.

## 17. Existing API Classes
Section 7; `ApVoucherApiClient.resolveSubLedger` is Customer-classified (used for the AR backfill).

## 18. Existing Data Sources
`ExcelApVoucherDataSource` (+Revert/Edit/Delete), `DbApVoucherDataSource` (+Revert/Edit/Delete), `ApiApVoucherDataSource`, `ApiApVoucherLifecycleDataSource`; supplier `MergedFinApVoucherDataSupplier`; `ApVoucherTag`/`ApVoucherTagState`/`ApVoucherTagStateClaimSupport` classify TAGGED vs UNTAGGED rows; backfill `ApVoucherTaggedBackfillStrategy`, `ApVoucherUntaggedBackfillStrategy`.

## 19. Known Limitations
Approval UI save wiring and `UiApprovalStrategy` not done; `updateApVoucher` has no `@Test` caller; API schema validation covers AP only and the TDS path has not run live with schema validation.

## 20. Missing Coverage
API edit and release tests; approval-driven flow live run.

## 21. Extension Guidelines
Add scenarios to the enums; share steps through `VoucherSaveFlowSteps`/`VoucherEditFlowSteps`; claim documents via `DocumentSelector.selectAtomic` and release in `finally`/`@AfterMethod`.

## 22. Regression Impact
Shared bases and popups also affect GV/AR; run `ap-mandatory` and `ar-ap-mandatory` for shared changes.

## Known pitfalls
- Run 20260930_163632 fixes: adjustment mismatch handled by Update-payment/Adjust-more popup in Create and Edit; shared steps extracted for AR/AP/GV (not run live: Needs Review).
- AP/AR pool starvation: direct logout bypassed `SessionManager`.
- Non-TDS advance picked a TDS vendor (fixed 2026-10-30, not re-run).
- Edit pagination scan needed a filter clear; unposted AP vouchers (approval) caused AR skips.
- Revert/Delete data needs the right tag state; claim rows before use.
- AP/AR API test-data mode (`testdata.source=API`) built 2026-10-28, compiles, not run live: Needs Review.

## Source of Truth
Test classes in section 15, `ApVoucherScenarioType`, `ApVoucherEditScenarioType`, `ApVoucherExecutionGroup`, `ApVoucherApiClient`.

## Status
Partially Verified (API data mode, approval: Needs Review)

See also: [EDIT_RULES](EDIT_RULES.md) - AP claim guards (period open, BRS) and the page rule "Date disabled on edit" are centralised; attachment tests `createApVoucherAdvanceAttachment` / `editApVoucherAttachment` (tag `AppFeature.ATTACHMENT`, suite `testng-attachment.xml`): [ATTACHMENT_FRAMEWORK_GUIDE](ATTACHMENT_FRAMEWORK_GUIDE.md).

## Last Reviewed
2026-11-19

## Known Gaps
Exact AP list-page class name and execution-group counts not re-read this review.
