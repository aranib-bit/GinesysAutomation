# API Test Example - `ApVoucherApiTest`

**Source:** `src/test/java/com/tests/Finance/Operations/Vouchers/ApVoucherApiTest.java` (extends `com.tests.WebApiTest`)

## Purpose
Creates AP Vouchers through WEBAPI with **no browser**. It executes the *same* test-data object the UI test (`CreateApVoucher`) fills the form from; only the execution differs (a request is posted). Results are validated and reported like the UI test (Test Data Resolution, SQL, DB validation via `APVoucherDbValidator`, Actual Results).

## Annotation pattern (real excerpt)
```java
@FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceAPVoucher",
        operation = AppOperation.ADD, scopes = TestScope.MANDATORY, type = TestType.API, platform = ApiPlatform.WEBAPI)
@TestCaseId("FIN-AP-API-ADD-ADV-NOTDS")
@Test(description = "Create AP Voucher - Advance Payment (no TDS) through WebAPI",
        dataProvider = "FinanceApVoucherData", dataProviderClass = MergedFinApVoucherDataSupplier.class)
public void createApVoucherAdvanceNoTdsViaApi(UserCredential user, MergedFinanceApVoucherData placeholder) {
    run(placeholder, "createApVoucherAdvanceNoTdsViaApi");
}
```
Key differences from a UI test: `type = TestType.API`, `platform = ApiPlatform.WEBAPI`, base class `WebApiTest`. API tests run **only when requested** (`-Dexec.speed=FAST` or `-Dfw.type=API`, `TestSelectionEngine#isUnrequestedApi`).

## Flow (real step names)
1. `"Login via WebAPI"` - `session()` returns an `ApiSessionBundle` (token login; may reuse the browser session's tokens or a second WEBAPI user from `UserPool`).
2. `"Resolve references via API"` - `ApVoucherApiRequestMapper.map(data, session)` turns names into codes; for document payments `PendingDocumentRecheck.verifyCurrentThread()` confirms reserved documents are still pending.
3. `"Create AP Voucher via API"` - `ap.createApVoucherExpectFailure(m.request())` (never throws; the status is asserted).
4. Assertions with `ApiAssert`:
```java
ApiAssert api = ApiAssert.on("Response")
        .statusIn(result[0], 200, 201)
        .jsonEquals(result[0], "success", true)
        .jsonNotBlank(result[0], "result.docScheme")
        .jsonNotBlank(result[0], "result.code");
```
5. `"Verify Save Result (API)"` - rootview read-back (`ap.fetchDocumentStatus`), rows rendered by `ApiValidationReporter.report(...)`; failures go to the `SoftAssert` in `VoucherSaveCtx`.
6. `"Schema Validation (API)"` (when `ValidationSwitches.Area.API` is on) - `SchemaValidationLog.begin()/blockingFailures()`.
7. DB validation (`APVoucherDbValidator`) and finalisation via `VoucherSaveFlowSteps`.

Teardown in `finally`: `DocumentReservationRegistry.releaseCurrentThread()`, `ReferenceSiteAmountRegistry.releaseCurrentThread()`, `DataClaims.releaseCurrentThread()`, `SchemaValidationLog.end()` - API tests have no UI teardown, so without this reserved documents starve later tests.

## Reusable patterns
- One private `run(placeholder, methodName)` shared by all scenarios.
- Not-applicable scenarios throw `SkipException(reason)` (e.g. client-side-only scenarios) instead of silently passing.
- Refusal scenarios post a deliberately spoiled payload and assert no voucher was created (`ApVoucherApiRequestMapper.isRefusalScenario`).
- Business refusals can arrive as HTTP 200; check the response's `success`/`allSucceeded()`.

## What not to copy
- Inline fully-qualified class names; the very long `run` body - extract steps in new code.
- Anything touching `data.isOnAccount()` unless your voucher has an advance/document split.
- Do not call `UserPool`/logout directly; use `ApiSessionBundle.logout()` semantics already handled by the base class.

## Related
`docs/api/API_AUTOMATION_ARCHITECTURE.md`, `docs/api/API_VALIDATION_STANDARDS.md`, [NEW_API_ENDPOINT_EXAMPLE.md](NEW_API_ENDPOINT_EXAMPLE.md), `docs/conventions/api-pojo-standard.md`.

## Source of Truth
`ApVoucherApiTest.java` lines 1-239 (read 2026-11-19).

## Status
Verified

## Last Reviewed
2026-11-19

## Known Gaps
`GeneralVoucherApiTest` and `ArVoucherCreateApiTest` follow the same shape but were not re-read. No standalone update (PUT) API test exists.
