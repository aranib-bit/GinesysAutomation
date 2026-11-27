# Finance Test Coverage (test-class level)

Companion to [AUTOMATION_COVERAGE_MATRIX.md](../../coverage/AUTOMATION_COVERAGE_MATRIX.md). Package `com.tests.Finance.Operations.Vouchers` unless noted. Ids receive a `-NN` invocation suffix at run time.

## General Voucher
| Class | Test case ids | Mode |
|---|---|---|
| `CreateGeneralVoucher` | `FIN-GV-ADD-COMBO`, `FIN-GV-ADD-MIXED` | UI |
| `CreateGeneralVoucherNegativeBoundary` | `FIN-GV-ADD-NEG` | UI |
| `EditGeneralVoucher` | `FIN-GV-EDIT-HEADER`, `-DETAIL`, `-PAYMENT` | UI (+DB snapshot) |
| `RevertGeneralVoucher` | `FIN-GV-REVERT` | UI |
| `DeleteGeneralVoucher` | `FIN-GV-DELETE` | UI |
| `GeneralVoucherApiTest` | `FIN-GV-API-ADD-COMBO`, `-MIXED` | API |
| `GeneralVoucherUiValidation` | `FIN-GV-UI-ADD`, `-ADD-FLOW`, `-EDIT`, `-NET-AMOUNT` | UI validation |

## AP Voucher
| Class | Test case ids | Mode |
|---|---|---|
| `CreateApVoucher` | `FIN-AP-ADD-ADV`, `-DOC`, `-DOC-MISMATCH`, `-NEG` | UI |
| `EditApVoucher` | `FIN-AP-EDIT-HEADER`, `-DETAIL-LINE`, `-PAYMENT-INFO`, `-DATE-DISABLED` | UI |
| `RevertApVoucher` | `FIN-AP-REVERT` | UI |
| `DeleteApVoucher` | `FIN-AP-DELETE` | UI |
| `ApVoucherApiTest` | `FIN-AP-API-ADD-ADV-NOTDS`, `-ADV-TDS`, `-DOC-SEL`, `-DOC-FIFO`, `-DOC-REFFIFO`, `-ADD-NEG` | API |
| `ApVoucherLifecycleApiTest` | `FIN-AP-API-REVERT`, `-DELETE` | API |
| `ApVoucherUiValidation` | `FIN-AP-UI-ADD`, `-EDIT` | UI validation |

## AR Voucher
| Class | Test case ids | Mode |
|---|---|---|
| `CreateArVoucher` | `FIN-AR-ADD-DOC`, `-NEG` | UI |
| `EditArVoucher` | `FIN-AR-EDIT` | UI |
| `DeleteArVoucher` | `FIN-AR-DELETE` | UI |
| `ArVoucherCreateApiTest` | `FIN-AR-API-ADD-DOC`, `-ADD-NEG` | API |
| `ArVoucherUiValidation` | `FIN-AR-UI-ADD`, `-EDIT` | UI validation |
| `com.tests.API.ArVoucherApiTest` | endpoint scenarios | API |

## Other
`ListViewVerification` (GV/AP/AR list filter, sort, search, paging, column operations; AP passing on staging, GV/AR and advanced filter pending), `GridColumnMenuSmokeVerification`, `PaymentReferenceTest`, Setup: `AccountClassLifecycle`, `AccountGroupLifecycle`, `CreateAccountGroup`.

## Gaps
No AR Revert class; no standalone Release or Document Adjustment test; `update*Voucher` API methods have no `@Test` caller (GV has `GeneralVoucherApiClientUnitTest`); GV API revert/delete tests absent although data sources exist.

## Coverage reporting
Each run writes `reports/runs/<runId>/Voucher_Coverage_Results.xlsx` (`CoverageCatalog`, `CoverageWorkbookBuilder`); flows Create, Edit, Revert, Delete, UI Validation.

## Source of Truth
`@TestCaseId` annotations in the classes above (grepped 2026-11-19).

## Status
Verified (ids); Partially Verified (modes)

## Last Reviewed
2026-11-19

## Known Gaps
Scenario counts per class not recomputed.
