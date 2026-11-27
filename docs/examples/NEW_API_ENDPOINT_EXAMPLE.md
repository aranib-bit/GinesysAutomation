# New API Endpoint Example

Chain: `WebApiEndpoints` (path) -> request factory (valid default body, no HTTP) -> POJO request/response -> client method (one HTTP call) -> validator/test. Standard: `docs/conventions/api-pojo-standard.md` (enforced by `ApiPojoStandardGuardTest`, whose `BASELINE` map of exceptions may only shrink).

## 1. Declare the endpoint once
**Source:** `src/main/java/com/gsl/api/webapi/WebApiEndpoints.java`
```java
public static final Endpoint VENDOR_CREATE = Endpoint.webApi("/VendorMaster/Create");
public static final Endpoint DOC_NUMBER_SCHEMES = Endpoint.finance("/docnumberschemes");
public static final Endpoint AP_CREATE = Voucher.root("ap");
public static final Endpoint AP_REVERT = Voucher.action("ap", "revert");
```
`Endpoint.webApi(...)` vs `Endpoint.finance(...)` selects the `Host` (`WEB_API` or `FINANCE_API`); base URIs come from `ApiConfig` (`api.properties`). **A client never writes a path literal.** Group new endpoints in the domain's nested class.

## 2. Client method
**Source:** `src/main/java/com/gsl/api/client/ApVoucherApiClient.java` (extends `FinanceVoucherLookupClient`, which extends `ApiClient`)
```java
/** POST Finance/api/vouchers/ap — the final save call. */
public ApVoucherCreateResponse createApVoucher(ApVoucherCreateRequest request) {
    return post(WebApiEndpoints.Voucher.root("ap"), request, ApVoucherCreateResponse.class);
}

public Response createApVoucherExpectFailure(ApVoucherCreateRequest request) {
    return postRawExpectFailure(endpointUrl(WebApiEndpoints.Voucher.root("ap")), request);
}

public ApVoucherCreateResponse updateApVoucher(ApVoucherCreateRequest request) {
    return put(WebApiEndpoints.Voucher.root("ap"), request, ApVoucherCreateResponse.class);
}
```
`ApiClient.validateResponse` throws `ApiException` on HTTP >= 400 or top-level `success=false`. Business refusals can be HTTP 200 (e.g. revert returns `VoucherActionResponse`; check `allSucceeded()`). Provide an `*ExpectFailure` raw variant for negative tests.

## 3. Wire into the session
Add the client to `ApiSessionBundle` (it holds ~15 clients) and construct it in `ApiSessionFactory`. Retry only transport failures (status 0 or 5xx), never 4xx. Secrets are redacted from logs.

## 4. Request factory and constants
`com.gsl.api.webapi.factory.*RequestFactory` (stateless, e.g. `ApVoucherRequestFactory`) builds a valid default body; constants in `webapi/constants/<Domain>Defaults`; environment-specific values from `ApiConfig`, never literals. Mapping from test data names to codes lives in `com.gsl.api.integration.*ApiRequestMapper`.

## 5. Schema and validation
Optional but expected: `src/test/resources/api-schemas/<METHOD>_<path>.{request,response}.schema.json` (plus `.response.refusal.schema.json`), validated by `ApiSchemaValidator`; level via `validation.api.level`. Assertions with `ApiAssert` (`statusIn`, `jsonEquals`, `jsonNotBlank`); see [API_TEST_EXAMPLE.md](API_TEST_EXAMPLE.md).

## 6. Test and docs
Add a scenario to the relevant `*ApiScenarioType` enum / test class with `@FrameworkAnnotation(type = TestType.API, platform = ApiPlatform.WEBAPI)`; update `docs/coverage/API_ENDPOINT_COVERAGE.md`.

## What not to copy
- Hardcoded base URLs/hosts (WebAPI host must match the UI host of the same environment).
- `GeneralVoucherApiBackfillStrategy`-style stubs that throw `UnsupportedOperationException`.
- Raw `Map` bodies - use Lombok POJOs with `@JsonProperty`/`@JsonInclude`.

## Source of Truth
`WebApiEndpoints.java`, `ApVoucherApiClient.java` (lines 136-163), `docs/conventions/api-pojo-standard.md`.

## Status
Partially Verified (no brand-new endpoint was implemented during this review)

## Last Reviewed
2026-11-19

## Known Gaps
`ApiSessionFactory` registration code not excerpted; `Endpoint.root/action` internals not read.
