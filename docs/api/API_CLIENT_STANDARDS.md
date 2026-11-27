# API Client Standards

Normative layering/POJO rules live in [../conventions/api-pojo-standard.md](../conventions/api-pojo-standard.md) (enforced by `ApiPojoStandardGuardTest`). This file records how the existing clients actually behave so new ones match.

## 1. Client creation
- Never `new` a client in a test. Obtain a bundle: `ApiSessionFactory.createForWebApi()` (or `withWebApiSession(fn)`), then use `bundle.apVoucherApiClient`, `bundle.arVoucherApiClient`, `bundle.generalVoucherApiClient`, etc. in `ApiSessionBundle`.
- New client = extend `ApiClient` (`com.gsl.api.core`); voucher clients for AP/AR extend `FinanceVoucherLookupClient` (declares `module()`, `menuShortCode()`, `voucherSegment()`, `rootviewSegment()`). `GeneralVoucherApiClient` extends `ApiClient` directly. Register the new client in `ApiSessionBundle`.

## 2. Base URL, hosts, endpoints
- Two hosts: `Host.WEB_API` (`webapi.baseuri` + `webapi.apiPrefix=/api`) and `Host.FINANCE_API` (`webapi.financeApiBaseUri`). `Endpoint.webApi(...)` / `Endpoint.finance(...)`.
- Every path is defined once in `com.gsl.api.webapi.WebApiEndpoints` (groups: `Cheque`, `Approval`, `GlobalUser`, `Party`, `Voucher`, `Lifecycle`, `DocumentAdjustment`, `User`, `ServiceInvoice`, `Grc`, `Dc`, `TransferOut`, `Audit`, `Auth`, `Item`, `Ledger`, `Lookup`, `DocScheme`, `Tds`). **No path literals in clients.**
- Query/path params: POJO + `QueryParams.toMap`; path segments by `voucherSegment()`.

## 3. Authentication and token lifecycle (WEBAPI)
1. `POST {webapi.baseuri}/token`, `grant_type=password`, form-encoded.
2. Response `access_token` → header `authorization`; `access_token2` → header `ginesysauth` (both `Bearer ...`). Single-tenant keys are snake_case, multi-tenant camelCase (`api.tenant.multiTenantNames`); `TokenResponse` accepts both via `@JsonAlias`.
3. Code `012` ("already logged in"): `GET /api/Session/KillUser?userId=` then retry once.
4. Code `555555555` (licence exhausted): wait `webapi.license.waitSeconds` × `webapi.license.retries` (default 10s × 12).
5. Logout: `GET /api/Session/Logout?userId=&sessionId=`.
6. PUBLICAPI: `PublicApiOAuth2Strategy` client-credentials, token cached statically, refreshed `publicapi.token.refreshMarginSeconds` early.
Credentials come from `UserPool` (`UsersList.xlsx`) — never hardcode; secrets via `Secrets` (see [../execution/CONFIGURATION_AND_ENVIRONMENTS.md](../execution/CONFIGURATION_AND_ENVIRONMENTS.md)).

## 4. Methods and responses
`ApiClient` offers `get`, `getAllPages`, `post`, `put`, `delete` plus `*Raw` and `*RawExpectFailure` (for negative tests; returns `ApiResult` of status/body/duration without throwing). `validateResponse` throws `ApiException` on HTTP ≥ 400 **or** top-level `success=false` (`ApiEnvelope.topLevelSuccess`).
Known response shapes to handle:
- GV lifecycle calls (revert/release/delete) refuse business rules as **HTTP 200** with the refusal in `result[].item3`; use the `*OrThrow` variants.
- Refused create returns PascalCase keys without `success`: `{Status, Message, Error{Code,...}}` (see schema refusal files).

### 4a. k6 parity
A new create/post client method also needs its k6 flow and backfill scenario (or a documented no-bulk decision): [K6_BULK_GENERATION_PARITY_GUIDE](K6_BULK_GENERATION_PARITY_GUIDE.md).

## 5. Retry and errors
Retry only on transport failure (status 0 or 5xx), never on a 4xx. Business refusals are returned/thrown, not retried. Secrets are redacted in logs.

## 6. Timeouts, logging, masking
HTTP timeouts follow `ApiConfig`/`NetworkConfig`. All calls are logged through `ApiCallReportLogger` (`com.gsl.reports`); body size limits come from `report.properties` (`report.api.log.body.max.chars`, `report.api.body.maxChars`, `report.api.body.arrayItems`, `report.api.body.maxCharsOnFailure`). Tokens/passwords are masked.

## 7. Client inventory (what exists)
| Client | Purpose |
|---|---|
| `ApVoucherApiClient` | create/update/revert/delete AP, TDS section + journal doc scheme, `resolveSubLedger` (customer-classified, for AR backfill) |
| `ArVoucherApiClient` | create/update AR, `resolveSubLedger` |
| `GeneralVoucherApiClient` | create/update/revert/release/delete, list/find/rootview, lookups, date-range helpers, UDF values, `chequeBooks()` |
| `FinanceVoucherLookupClient` | doc scheme, cash/bank, sub-ledger pages, reference site, `fetchDocumentStatus`, `fetchVoucherHeader`, shared revert/release/delete |
| `DocumentAdjustmentApiClient` | `untagAllAdjustments`, `fetchPendingDocuments`, `fetchReferenceSitePending` (**no create/tag call captured**) |
| `LedgerApiClient`, `SubLedgerOthersApiClient`, `VendorApiClient`, `CustomerApiClient`, `TdsMasterApiClient`, `ChequeBookApiClient`, `PartyMasterWebApiClient`, `ApprovalApiClient`, `AuditLogApiClient`, `DocSchemeAdminApiClient` | masters and support |
| `ItemApiClient`, `GrcApiClient`, `DcApiClient`, `TransferOutApiClient`, `ServiceInvoiceAdhocApiClient` | k6-mirrored inventory/procurement flows |

## 8. Boundaries
- Tests never call `ApiClient` HTTP methods directly for setup; they use fixtures/data sources/services.
- Clients hold no workflow; find-or-create and retries belong to `com.gsl.service`.
- Do not mix data-source mode with run mode: `testdata.source=API` means data is gathered via the API, not that the test is an API test.

## Source of Truth
`com.gsl.api.core.ApiClient`, `WebApiSessionClient`, `ApiSessionFactory`, `ApiSessionBundle`, `WebApiEndpoints`, `com.gsl.api.client.*`, `ApiPojoStandardGuardTest`.

## Status
Verified (class existence); behaviour from code reading.

## Last Reviewed
2026-11-19

## Known Gaps
- Exact HTTP timeout keys not enumerated (TODO(verify) in `NetworkConfig`/`ApiConfig`).
- `ChequeBookApiClient`, `PartyMasterWebApiClient`, `ApprovalApiClient` live in `webapi/client`, other clients in `api/client` — check which package a new client should join.
