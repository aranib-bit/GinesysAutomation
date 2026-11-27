# API Automation Architecture

## 1. Purpose
The API layer (`com.gsl.api.*`) serves three roles: (a) API-mode tests (create/lifecycle of AP/AR/GV vouchers and inventory/procurement endpoints), (b) **test-data backfill** (creating vouchers, masters, schemes the UI/DB tests need), and (c) **validation** (API state/audit checks, used when `db.available=no`). It is independent of UI; hybrid tests combine API setup + UI action + DB/API validation.

Keep three things separate (see memory `feedback_data_source_vs_run_mode`):
- **Data source** (`testdata.source` = EXCEL/DB/API): how data is *gathered*.
- **Run mode / platform** (`@FrameworkAnnotation.type` WEB/API, `platform` WEBAPI/PUBLICAPI): how the test *executes*.
- **Validation** (`validation.ui|api|db.enabled`, `db.available`): how results are *checked*.

## 2. Layers

```mermaid
flowchart TD
    T[TestNG test - WebApiTest / WebTest] --> F[Fixture / Scenario enum - api.fixture, DataSetup]
    F --> M[Request mapper - api.integration *ApiRequestMapper]
    M --> RF[Request factory - webapi.factory *RequestFactory]
    RF --> C[Client - api.client *ApiClient extends ApiClient]
    C --> EP[WebApiEndpoints registry]
    C --> S[ApiSessionBundle / ApiSessionFactory]
    S --> A[Auth: WebApiTokenAuthStrategy / PublicApiOAuth2Strategy]
    C --> H[HTTP - RestAssured]
    H --> ERP[ERP WebAPI / Finance API]
    H --> R[Response -> ApiResult]
    R --> V[ApiClient.validateResponse + domain *ApiValidator + ApiSchemaValidator]
    V --> RP[ApiCallReportLogger -> Extent]
```

| Layer | Package | Responsibility |
|---|---|---|
| Core | `com.gsl.api.core` | `ApiClient` (base HTTP), `ApiSessionFactory`, `ApiSessionBundle`, `ApiSessionManager` (thread-local), `WebApiSessionClient`, auth strategies, `SessionTokens`, `LiveApiSessions` |
| Endpoints | `com.gsl.api.webapi.WebApiEndpoints` | All paths as `Endpoint(Host, path)` |
| Factories | `com.gsl.api.webapi.factory` | Stateless valid-default request bodies (e.g. `ApVoucherRequestFactory`) |
| Clients | `com.gsl.api.client` | One HTTP call per method; `FinanceVoucherLookupClient` shared base for AP/AR/GV lookups |
| Integration | `com.gsl.api.integration` | Map test data (names) to API requests (codes): `ApVoucherApiRequestMapper`, `*DataSetup`, `DocSchemeProvisioner`, `VoucherDocSchemeSupport` |
| Fixture | `com.gsl.api.fixture.*` | `*ApiScenarioType` enums for positive/negative endpoint scenarios |
| Validator | `com.gsl.api.validator` | `ApiResponseValidator`, `ApiAssert`, `ApiResult`, domain validators, `schema/ApiSchemaValidator` |
| Bulk | `com.gsl.api.bulk` | k6 provisioners (`K6Runner`, `PartyBulkProvisioner` etc.) for large quantities |
| Services | `com.gsl.service` | Workflow, retries, find-or-create |

Layering rules (one HTTP call per client method, factories do no HTTP, retry only on transport failure) are defined in [../conventions/api-pojo-standard.md](../conventions/api-pojo-standard.md) and enforced by `ApiPojoStandardGuardTest` (its `BASELINE` map may only shrink). Do not duplicate them here.

## 3. Platforms and authentication
| Platform | Auth | Pool | Status |
|---|---|---|---|
| `WEBAPI` | Token login (`WebApiSessionClient`, `WebApiTokenAuthStrategy`) | `UserPool` (`UserType.WEBAPI`) | Full |
| `PUBLICAPI` | OAuth2 client-credentials (`PublicApiOAuth2Strategy`) | none | **Auth only — no business endpoints implemented**; `publicapi.enabled=false` in staging, `clientId=CHANGE_ME` |
| `K6BULK` | subprocess (`K6Runner`) | n/a | Rejected by `ApiSessionFactory.create` (not a session) |
| SSO | `WebApiSsoAuthStrategy` | — | Stub, fails fast; `webapi.sso.loginUrl` blank everywhere |

WEBAPI token flow (details in `API_CLIENT_STANDARDS.md`): `POST {webapi.baseuri}/token` (password grant) → `access_token` + `access_token2`, sent as `authorization` and `ginesysauth` headers. Code `012` → `GET /api/Session/KillUser` and retry; `555555555` → licence wait/retry. The same headers work against the Finance API host (`webapi.financeApiBaseUri`).

**Host rule:** the WebAPI host in `api.properties` must be the same environment as the UI host. A mismatch (stage-ideal vs clone-stage-ideal) made the API report success while records never reached the DB the tests read (fixed 2026-10-02).

## 4. Session lifecycle
- `ApiSessionFactory.createForWebApi()` / `createForWebApi(UserCredential)` / `createForPublicApi()` / `withWebApiSession(fn)` build an `ApiSessionBundle` holding user id, session id and ~15 typed clients (`arVoucherApiClient`, `apVoucherApiClient`, `generalVoucherApiClient`, `documentAdjustmentApiClient`, `ledgerApiClient`, …).
- `bundle.logout()` ends the server session and releases the pool user if the bundle acquired it. Borrowed sessions (token reuse) never log out.
- **Token reuse** (`backfill.auth.mode` = `AUTO` | `SESSION_TOKENS` | `SECOND_USER`): in `AUTO`, the browser login's tokens (captured by `com.gsl.network.SessionTokenCapture` into `SessionTokens`) are reused via `ApiSessionFactory.borrowBrowserSession`; otherwise a second WEBAPI user is taken from `UserPool.acquireForWebApi`. `LiveApiSessions` registers live specs by userId (used by the approval workflow so an approver is not logged in twice).
- When `db.available=no`, `NoDbApiSession` shares one session for API-based validation.

## 5. API vs UI vs hybrid
- **API tests**: `WebApiTest` base (`src/test/java/com/tests/WebApiTest.java`), annotated `type=TestType.API`. API tests are excluded by default by `AnnotationMethodInterceptor` (`isUnrequestedApi`); select with `-Dfw.type=API` or `-Dexec.speed=FAST` / profiles `ar-api`, `gv-api`.
- **Hybrid**: `EditGeneralVoucher` uses `ApiGeneralVoucherEditDataSource` (fresh voucher built through the API) → UI edit → snapshot/API audit validation.
- **Backfill**: `DataAvailabilityGuard.selectOrBackfill` → `BackfillStrategy` implementations in `com.gsl.database.finance` (see [../data/TEST_DATA_LIFECYCLE.md](../data/TEST_DATA_LIFECYCLE.md)).

## 6. Configuration
`ApiConfig` (Owner) reads `env/<env>/api.properties` over `config/api.properties`; defaults live in `@DefaultValue` annotations (the shipped file has many blank commented lines). Families: `webapi.*`, `publicapi.*`, `datasetup.<x>.strategy`, `datafallback.*`, `backfill.*`, `approval.*`, `fixture.*` (still `CHANGE_ME`), `k6.*`, `docscheme.fill.*`, `api.tenant.active`, `api.tenant.multiTenantNames`. `FrameworkConfig` adds `api.parallel.threads`, `api.rows`, `validation.api.*`.

## 6a. Where the API calls come from
Calls are **discovered from the UI the first time** (recorded HAR), codified into endpoint, POJO, factory, client and schema, then reused by API/backfill runs; lookups owned by other masters are found by browsing those masters' UIs with capture on. See [UI_DISCOVERED_API_WORKFLOW](UI_DISCOVERED_API_WORKFLOW.md).

## 7. Extension recipe
See [API_CLIENT_STANDARDS.md](API_CLIENT_STANDARDS.md), [PAYLOAD_AND_SCHEMA_GUIDE.md](PAYLOAD_AND_SCHEMA_GUIDE.md) and [../examples/NEW_API_ENDPOINT_EXAMPLE.md](../examples/NEW_API_ENDPOINT_EXAMPLE.md). Reuse existing clients before creating new ones.

## Source of Truth
`com.gsl.api.core.*`, `com.gsl.api.client.*`, `com.gsl.api.webapi.*`, `com.gsl.api.integration.*`, `com.gsl.api.validator.*`, `com.gsl.config.ApiConfig`, `src/test/resources/{config,env/<env>}/api.properties`, `docs/conventions/api-pojo-standard.md`.

## Status
Verified (class existence); behaviour descriptions come from code reading, not live runs.

## Last Reviewed
2026-11-19

## Known Gaps
- Other environments' `api.properties` not compared with staging.
- `PublicApiPartyMasterGateway` (service/party) behaviour not verified.
- `APITest` Javadoc still mentions basic auth although the real flow is the token login via `session()`.
- `UserCredentialLoader` Javadoc mentions a `UserType.API` that no longer exists.
