# API Endpoint Coverage

Endpoints from `WebApiEndpoints` (hosts `WEB_API` and `FINANCE_API`) and whether a test exercises them. Paths are as registered (prefix `webapi.apiPrefix=/api` on WebAPI; Finance API base `webapi.financeApiBaseUri`).

## Vouchers (Finance API)
| Endpoint | Method | Automated | Test class / use | Validation |
|---|---|---|---|---|
| `/vouchers/ap` | POST | Yes | `ApVoucherApiTest`, backfill | Response + schema + DB |
| `/vouchers/ap` | PUT | **No test** | `updateApVoucher` has no `@Test` caller | - |
| `/vouchers/ap/revert` | POST | Yes | `ApVoucherLifecycleApiTest` (`FIN-AP-API-REVERT`) | Response + DB |
| `/vouchers/ap/release` | POST | Backfill/approval only | - | - |
| `/vouchers/ap` | DELETE | Yes | `ApVoucherLifecycleApiTest` (`FIN-AP-API-DELETE`) | Response + DB |
| `/vouchers/ar` | POST | Yes | `ArVoucherCreateApiTest`, `com.tests.API.ArVoucherApiTest` | Response + DB |
| `/vouchers/ar` PUT/revert/release/delete | - | **No** standalone tests | clients exist | - |
| `/vouchers/general` | POST | Yes | `GeneralVoucherApiTest` | Response + state/audit checks |
| `/vouchers/general` | PUT | Unit test only | `GeneralVoucherApiClientUnitTest` | - |
| `/vouchers/general/revert`, `/release`, DELETE | - | Fixtures only | `ApiGeneralVoucherEditFixtures`, data sources | - |
| `/vouchers/{apvouchers,arvouchers,generalvouchers}/rootview` | GET | Yes (used for status) | `fetchRootView`, `fetchDocumentStatus` | status P/U |
| `/vouchers/{seg}/validations/voucherdate` | POST | Yes | `validateVoucherDate`, `ValidDateRangeFinder` | - |
| `POST /vouchers/generalvouchers` (list) | POST | Yes | `listGeneralVouchers` | - |

## Lookups and masters
`/docnumberschemes`, `/ledgers`, `/ledgers/cashbankledgers`, `/subledgers`, `/sites`, `/tdssection/tdsname`, `/cheques`: used by clients and data setup (no direct assertions). `/cheques/duplicatecheques`, `/cheques/create` (`ChequeBookApiClient`), Party (Vendor/Customer create/list), `MenuDocScheme/*`, `AdmOrganizationSite/*`, TDS master endpoints, `AccountClass/Create`: used for backfill/provisioning.

## Document adjustment
`POST /documentAdjustments` (untag): used by `DocumentAdjustmentFlow`. `GET /DocumentAdjustments/{apvoucher|arvoucher}` and `/{ap|ar}/reference`: used for pending lookup. No tag-creating endpoint captured.

## Approval
`ApprovalEntityConfig/GetEntityConfigs`, `ApprovalAction/IsWorkflowEnabled`, `ApprovalRulePriority/GetActiveVersion`, `ApprovalRule/Get`, `ApprovalHierarchy/Get`, `ApprovalInbox/GetPending|GetArchive`, `ApprovalAction/GetStatus|GetApprovalPath|Approve`: unit-tested via gateways; not run live.

## Inventory / Procurement
Item, GRC, DC, Transfer Out (`/SI/*`), Service Invoice Adhoc (10 calls): endpoint scenario tests `ItemApiTest`, `GrcApiTest`, `DcApiTest`, `TransferOutApiTest`, `ServiceInvoiceAdhocApiTest`, `ArVoucherApiTest` (fixture values in `api.properties` are `CHANGE_ME`).

## Auth / session
`POST /token` (no schema), `GET /api/Session/KillUser`, `GET /api/Session/Logout` (documented as 100% broken in an earlier perf finding - Needs Review), PUBLICAPI client-credentials token (disabled in staging).

## Audit
`AuditLogApiClient` read-only; `AuditApiReader`.

## Schema coverage
28 promoted schemas under `src/test/resources/api-schemas/` (plus `draft/`, `samples/`); refusal schemas for create AP, rootview and token; wired only for AP.

## Source of Truth
`WebApiEndpoints`, `com.gsl.api.client`, `com.tests.API`, `Finance/Operations/Vouchers/*Api*Test`.

## Status
Partially Verified

## Last Reviewed
2026-11-19

## Known Gaps
Release and PUT endpoints for AR/GV not confirmed against live traffic; exact HTTP paths for AR/GV segments come from `Lifecycle` constants.
