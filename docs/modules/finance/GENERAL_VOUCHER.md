# General Voucher Automation Knowledge

## 1. Feature Overview
General Voucher (GV) records multi-line debit/credit journals with optional payment information. Menu short code `FinanceGenVoucher`; rootview segment `generalvouchers`.

## 2. Business Purpose
Post expense, income, asset and liability entries across ledgers, sub-ledgers and sites, with cash/bank payment variants.

## 3. UI Navigation
`NavigationUtils.navigateToFinanceSideMenu(home, MainMenuType.OPERATIONS, OperationsMenuType.<GV entry>, GeneralVoucherListPage.class)`; then `clickAdd()` to `GeneralVoucherAdd`.

## 4. API Endpoints
`POST /vouchers/general` (create), `PUT` (edit, Unposted only), `/vouchers/general/revert`, `/release`, `DELETE`, `POST /vouchers/generalvouchers` (list, JSON-string filter), `.../rootview`, `/vouchers/general/validations/voucherdate`. Client: `GeneralVoucherApiClient` (extends `ApiClient` directly).

## 5. Existing Automation Coverage
See section 15 and [FINANCE_TEST_COVERAGE.md](FINANCE_TEST_COVERAGE.md).

## 6. UI Architecture Used
`GeneralVoucherListPage` (extends `VoucherListPageBase<GeneralVoucherListGridHeader, GeneralVoucherMainGrid, GeneralVoucherListFooter, GeneralVoucherAdd, GeneralVoucherListPage>`), `GeneralVoucherAdd` (facade; implements `CashBankParent`, `VerifiablePage`), components in `pages/pagecomponent/Finance/Operations/GeneralVoucher`: `GeneralVoucherDocumentInformation`, `GeneralVoucherExpenseIncomeDetail`, `GeneralVoucherMainGrid`, `GeneralVoucherFooter`, `GeneralVoucherListFooter`, `GeneralVoucherListGridHeader`. Payment popups `GvPaymentInformationPopup`, `GvReceiptPaymentInformationPopup`.

## 7. API Architecture Used
`GeneralVoucherApiClient`, `GeneralVoucherApiRequestMapper` (names to codes), `GeneralVoucherApiBackfillStrategy` (stub, throws `UnsupportedOperationException`), `ApiGeneralVoucher*DataSource`.

## 8. Test Data Requirements
GL ledgers by line type, sub-ledgers from `finsl_gl`, sites from `fingl_site`/`finsl_gl_site`, cash/bank ledgers, cheque books, an open doc scheme (`GV Test` when exhausted), valid accounting-year dates. Excel: `Finance/GeneralVoucher.xlsx` sheets `DocumentInformation`, `ExpenseIncomeDetail`, `SiteAllocation`, `RevertVoucherInfo`, `EditVoucherInfo`.

## 9. Business Rules
- Line types (`GlLineType`) from `fingl.slapp`/`fingl.costapp`: Type1 neither, Type2 site only, Type3 site + sub-ledger. Site=No with SubLedger=Yes unsupported.
- Expense/Income ledgers are always site applicable, so Type1 is impossible for them.
- The DB is authoritative for a GL's type; Excel `Expected GL Type` is a soft assertion.
- Allocate Sites popup requires pending amount 0.
- Cash payment cannot be post-dated.

## 10. Transaction Lifecycle
See [TRANSACTION_LIFECYCLE.md](../../domain/TRANSACTION_LIFECYCLE.md).

## 11. Supported Operations
Create (UI, API), Edit (UI), Revert (UI), Delete (UI), Release (API client only, used in edit fixtures).

## 12. Supported Scenario Combinations
- Create: `GeneralVoucherCombinations` = 16 (type, shape, side) tuples x 2 reversal x 4 payment variants = 128, plus multi-count variants forced to REGRESSION_PHASE2 (Round 12). Tiers (current, `GeneralVoucherCombinations` Round 21): MANDATORY 7, PHASE1 12, PHASE2 46, PHASE3 63. Cash-type payments are out of MANDATORY because of the post-dating rule.
- **Doc inconsistency:** the Javadoc in `GeneralVoucherExecutionGroup` says 9/10/46/63. That text is stale; `GeneralVoucherCombinations.resolveExecutionGroup` is the live logic.
- Negative: `GeneralVoucherScenarioType` includes `NEG_SITE_ALLOCATION_PENDING`, `NEG_SUBLEDGER_REQUIRED`, `NEG_SITE_NOT_ALLOCATED`, `NEG_CASH_POST_DATED` (full list TODO(verify)).
- Edit: `GeneralVoucherEditCombinations` = 30 scenarios (9 MANDATORY, 21 REGRESSION_PHASE1), gate `gv.edit.group`; header (first day, random day, Posted source, cross-year negative, future date Bank positive vs Cash negative, reference-only, remarks-only, date-only, closed-period negative), detail (Type1, other shapes, narration regression), payment-info edits including `PaymentInfoDateScenario`. Entry method (`VoucherEditEntryMethod`, e.g. `ACTIONS_EDIT`) alternates by index.
- Tags: `GeneralVoucherTag` (`gv.tag`, e.g. EXPENSE, ASSET, TYPE2_SITE_ONLY).

## 13. Validation Rules
UI contract validation (`VoucherUiValidationStage`, soft, deferred); save message; DB; snapshot diff for edits; API state/audit checks. Audit (`aud2_*` / AuditLog) check and how to extend it: [AUDIT_CHECK_GUIDE](../../ai/AUDIT_CHECK_GUIDE.md) (`FIN-GV-ADD-MIXED`, Edit, Delete and Revert carry `AppFeature.AUDIT`).

## 14. Database Validation
`GeneralVoucherDbValidator`, `FinVchMainGvValidator`, `FinPostValidator`, `FinCostTagValidator`, `ChequeBookValidator`; edit via `SnapshotService` + `DiffEngine` + `GeneralVoucherEditChangeSets` and `aud2_*` audit tables (`Aud2SnapshotDao`).

## 15. Existing Test Classes
`com.tests.Finance.Operations.Vouchers`: `CreateGeneralVoucher` (`FIN-GV-ADD-COMBO`, `FIN-GV-ADD-MIXED`), `CreateGeneralVoucherNegativeBoundary` (`FIN-GV-ADD-NEG`), `EditGeneralVoucher` (`FIN-GV-EDIT-HEADER`, `-DETAIL`, `-PAYMENT`), `RevertGeneralVoucher` (`FIN-GV-REVERT`), `DeleteGeneralVoucher` (`FIN-GV-DELETE`), `GeneralVoucherApiTest` (`FIN-GV-API-ADD-COMBO`, `-MIXED`), `GeneralVoucherUiValidation` (`FIN-GV-UI-ADD`, `-ADD-FLOW`, `-EDIT`, `-NET-AMOUNT`). Ids get a `-NN` invocation suffix, e.g. `FIN-GV-EDIT-HEADER-01`.

## 16. Existing UI Classes
See section 6; popups `AllocateSitesPopup`, `DocumentPopup`, `PaymentInformationPopup`, `DocumentMessageBox`.

## 17. Existing API Classes
`GeneralVoucherApiClient`, `GeneralVoucherApiRequestMapper`, `GeneralVoucherApiStateChecks`, `GeneralVoucherEditApiValidator`, `GeneralVoucherApiAuditChecks`, `AuditApiReader`, `ApiGeneralVoucherEditFixtures`.

## 18. Existing Data Sources
Excel: `ExcelGeneralVoucherDataSource`, `...EditDataSource`, `...RevertDataSource`. DB: `DbGeneralVoucherDataSource`, `...Revert/Edit/Delete/Release`. API: `ApiGeneralVoucherDataSource`, `...Edit/Revert/DeleteDataSource`. Supplier `MergedFinGeneralVoucherDataSupplier` (`FinanceGeneralVoucherData`, `FinanceGeneralVoucherDataApi`). Fixtures: `GeneralVoucherFixtureFactory`, `GeneralVoucherTemplateLoader`, `GeneralVoucherPredicateFactory`.

## 19. Known Limitations
Release has no standalone test; API Revert/Delete tests for GV not found (data sources exist); `GeneralVoucherApiBackfillStrategy` is a stub; `//TODO-` locators in `VoucherMainGridBase`.

## 20. Missing Coverage
Standalone Release, API edit `@Test`, GV API revert/delete tests.

## 21. Extension Guidelines
Add scenarios as enum entries in the scenario/combination classes, not new test classes; reuse `GeneralVoucherPredicateFactory`; derive edit dates through `AccountingPeriodResolver`; keep labels in enums ([ENUM_AND_LABEL_STANDARDS.md](../../ui/ENUM_AND_LABEL_STANDARDS.md)).

## 22. Regression Impact
Changes to `VoucherListPageBase`, `VoucherMainGridBase`, `VoucherFooterBase`, `PaymentInformationPopup`, `SelectDocumentPopup` also affect AP and AR. Run `gv-mandatory`, `ap-mandatory`, `ar-mandatory` for shared-base changes.

## Known pitfalls (from past fixes)
- Chronic EDIT failures came from a filter wait returning before reload, unverified double-click, and Remarks combo character loss (fixed 2026-10-12; GV run 28/28; later runs hit a staging DB trigger bug on `payment_method`).
- EditGeneralVoucher could not find vouchers behind a stale "Last 7 Days" filter; `clearFilterAndRefreshList()` now on `VoucherListPageBase`.
- Mouse-wheel scroll fallback declared end-of-list after 2 quick reads; fixed with a re-confirmed no-progress check driven by `WaitConfig` (`selectdoc.*`).
- "Wrong accounting year" save failures from `LocalDate.now()`; fixed with `AccountingPeriodResolver`.
- Multi-row payment (payment per grid row, Bank header, config-weighted cheque/neft/none) compiled but not run live: Needs Review.
- qaprod: 28/28 mandatory pass with API backfill of ledger/sub-ledger/cheque-book (2026-10-27).
- 9 data-lack skips fixed by site backfill (9/9 live, 2026-11-02); borrowed-token backfill path not yet exercised live.

## Source of Truth
Test classes listed in section 15; `GeneralVoucherCombinations`, `GeneralVoucherEditCombinations`, `GeneralVoucherExecutionGroup`, `GeneralVoucherScenarioType`.

## Status
Partially Verified (multi-row payment, borrowed-token path: Needs Review)

See also: [EDIT_RULES](EDIT_RULES.md) - the Edit claim / date / expected-outcome rules (period, BRS, Cash vs Bank, instrument date) are centralised; attachment tests `createGeneralVoucherAttachment` / `editGeneralVoucherAttachment` (tag `AppFeature.ATTACHMENT`, suite `testng-attachment.xml`): [ATTACHMENT_FRAMEWORK_GUIDE](ATTACHMENT_FRAMEWORK_GUIDE.md).

## Last Reviewed
2026-11-19

## Known Gaps
Full `GeneralVoucherScenarioType` list not read; Excel sheet contents not re-opened this review.
