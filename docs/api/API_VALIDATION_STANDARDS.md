# API Validation Standards

## 1. Validation layers
| Layer | Class | What it checks |
|---|---|---|
| Transport/envelope | `ApiClient.validateResponse`, `ApiEnvelope` | HTTP ≥ 400 or top-level `success=false` → `ApiException` |
| Basic assertions | `ApiResponseValidator` (`requireSuccess`, `requireNonBlank`) | status/field presence |
| Soft checks with report rows | `ApiAssert` + `ApiCheckRow` (`on`, `status`, `statusIn`, `jsonEquals`, `jsonNotBlank`, `equal`, `that`), `ApiResult` | Check/Expected/Actual/Status tables |
| Domain validators | `ApVoucherApiValidator`, `ArVoucherApiValidator`, `ItemApiValidator`, `GrcApiValidator`, `DcApiValidator`, `TransferOutApiValidator`, `ServiceInvoiceAdhocApiValidator` | business fields |
| Schema | `ApiSchemaValidator` | JSON schema per endpoint (AP only today) |
| State/audit (GV) | `validation/api`: `GeneralVoucherApiStateChecks`, `GeneralVoucherEditApiValidator`, `GeneralVoucherApiAuditChecks`, `AuditApiReader` | post-state via rootview/audit |
| No-DB substitute | `NoDbApiSession` | shared session when `db.available=no` |

## 2. Switches (keep separate)
- `validation.api.enabled` (yes/no), `validation.api.level` = `BLOCKING` (default) | `STAGED` | `REPORT_ONLY`.
- `validation.db.enabled` (forced off when `db.available=no`), `validation.nodb.mode` = `API` (default) | `SKIP` — decides what replaces DB-derived validation.
- Report visibility only: `report.validation.api.enabled` in `report.properties` (if `no`, validation still runs and fails the test; only Failed/Known-issue rows show).
- `validation.*` decides **whether** a validation runs; `report.validation.*` decides **how much shows**. Neither is a run mode and neither is a data source.

## 3. Rules
1. Assert HTTP status **and** business result; GV lifecycle refusals arrive as HTTP 200 (`result[].item3`) — use `*OrThrow`.
2. Negative tests use `*RawExpectFailure` / `createXxxExpectFailure` and assert the refusal text/code (examples seen: `'cashBankGL' cannot be null`, `Net Amount cannot be 0`, `Amount cannot be 0 or negative`).
3. After a create, verify through rootview/`fetchVoucherHeader` and, where DB is available, `ARVoucherDbValidator`-style DB validators; with no DB, API state checks.
4. API/UI cross-validation: `GeneralVoucherEditApiValidator` + snapshot engine (`com.gsl.validation.snapshot`) in the hybrid edit test.
5. Idempotency is not supported/tested — TODO(verify).
6. Evidence: every call is logged by `ApiCallReportLogger`; the report has an "API Validation" node (see [../execution/LOGGING_AND_REPORTING.md](../execution/LOGGING_AND_REPORTING.md)).
7. Never claim an API test passed without running it against the environment (`-Dfw.type=API`).

### 3a. Contract drift
New, missing or changed request/response parameters: what is detected today (missing, type, enum) and what is not (new response fields, new optional request fields), the proposed checks and the alert channels are in [API_CONTRACT_DRIFT_GUIDE](API_CONTRACT_DRIFT_GUIDE.md).

## 4. Ready-made negative scenarios
`*ApiScenarioType` enums in `com.gsl.api.fixture.*` (AR voucher, DC, GRC, Item, ServiceInvoiceAdhoc, TransferOut) e.g. `CREATE_AR_VOUCHER_POSITIVE`, `FETCH_SUB_LEDGERS_NEGATIVE_INVALID_SITE`, `CREATE_ITEM_NEGATIVE_MISSING_MANDATORY_FIELDS`. `fixture.*` values in `api.properties` are still `CHANGE_ME`.

## Source of Truth
`com.gsl.api.validator.*`, `com.gsl.validation.api.*`, `FrameworkConfig`, `ReportConfig`.

## Status
Verified (classes); behaviour from code reading.

## Last Reviewed
2026-11-19

## Known Gaps
- Schema validation wired only in AP API tests.
- No idempotency tests.
- Per-domain validator rules not enumerated.
