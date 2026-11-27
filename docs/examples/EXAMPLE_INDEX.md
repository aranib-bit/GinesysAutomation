# Example Index

Verified reference implementations. Examples are **patterns**, not copy-paste templates: never copy hardcoded ids, test data, credentials or environment assumptions.

| Need | Example doc | Source class (path under `src/`) |
|---|---|---|
| UI create test | [UI_TEST_EXAMPLE.md](UI_TEST_EXAMPLE.md) | `test/java/com/tests/Finance/Operations/Vouchers/CreateGeneralVoucher.java` |
| API create test | [API_TEST_EXAMPLE.md](API_TEST_EXAMPLE.md) | `test/java/com/tests/Finance/Operations/Vouchers/ApVoucherApiTest.java` |
| Hybrid (API/DB fixture + UI + snapshot) | [HYBRID_TEST_EXAMPLE.md](HYBRID_TEST_EXAMPLE.md) | `test/java/com/tests/Finance/Operations/Vouchers/EditGeneralVoucher.java` |
| New page / locators | [NEW_PAGE_IMPLEMENTATION_EXAMPLE.md](NEW_PAGE_IMPLEMENTATION_EXAMPLE.md) | `main/java/com/gsl/pages/Finance/Operations/Common/SelectDocumentPopup.java`, `.../pages/enums/CommonButton.java` |
| Master (Setup) create test + target scenario/validator/report pattern | [MASTER_CREATE_TEST_EXAMPLE.md](MASTER_CREATE_TEST_EXAMPLE.md) | `test/java/com/tests/Procurement/Setup/CreateVendor.java`, `main/java/com/gsl/flow/master/SubLedgerSaveFlowSteps.java`, `main/java/com/gsl/validation/db/master/SubLedgerDbValidator.java` |
| New API endpoint | [NEW_API_ENDPOINT_EXAMPLE.md](NEW_API_ENDPOINT_EXAMPLE.md) | `main/java/com/gsl/api/webapi/WebApiEndpoints.java`, `.../api/client/ApVoucherApiClient.java` |

## Other representative classes (not yet written up)
- UI validation: `GeneralVoucherUiValidation` (profile `gv-ui`), `VoucherUiValidationStage`; wiring excerpts (`ApVoucherAdd.uiStage()`, flow order) in [MASTER_CREATE_TEST_EXAMPLE.md](MASTER_CREATE_TEST_EXAMPLE.md) part B6, with the Planned master target pattern.
- Actual Results wiring: `ActualResultsHolder`, `ActualResultsLogger`, `FinanceDomainReporter`, deposit points in `GeneralVoucherDbValidator` / `ChequeBookValidator`, seeding in `CreateGeneralVoucher`; recipe in [ACTUAL_RESULTS_GUIDE](../ai/ACTUAL_RESULTS_GUIDE.md).
- Audit check: `EditGeneralVoucher` / `DeleteGeneralVoucher` / `RevertGeneralVoucher` and `CreateGeneralVoucher.createGeneralVoucherMixedTypes` (`AppFeature.AUDIT`), `GeneralVoucherPredicateFactory`, `GeneralVoucher*ChangeSets`, `GeneralVoucherApiAuditChecks`; recipe in [AUDIT_CHECK_GUIDE](../ai/AUDIT_CHECK_GUIDE.md).
- Revert/Delete: `RevertGeneralVoucher`, `DeleteGeneralVoucher`, `RevertApVoucher`, `DeleteApVoucher`.
- API lifecycle: `ApVoucherLifecycleApiTest`, `ArVoucherCreateApiTest`, `GeneralVoucherApiTest`.
- Setup screens: `AccountClassLifecycle`, `AccountGroupLifecycle`, `CreateAccountGroup`, `CreateVendor` (written up in MASTER_CREATE_TEST_EXAMPLE.md).
- Inventory: `CreateItem`, `CreateGroup`, `CreateCategory`; Procurement: `Receipts`.
- Not present (do not invent): standalone Release test, AR Revert test, standalone Document Adjustment test, PUBLICAPI business endpoints, update (PUT) API tests.

## Source of Truth
Classes listed above (read 2026-11-19).

## Status
Verified for the five primary examples and the master create example (excerpts read from source). Part B of the master example is the target pattern for all new create/edit/delete flows; master (`finsl`) equivalents are Planned.

## Last Reviewed
2026-11-20

## Known Gaps
"Other representative classes" were located but not opened; verify before relying on them.
