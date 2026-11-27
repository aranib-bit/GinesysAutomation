# API POJO standard (WebAPI, Finance API, PUBLICAPI)

Every API call in `com.gsl.api` is written the same way, so a new endpoint is a short, predictable change and a platform (WEBAPI today,
PUBLICAPI next) can be swapped by configuration. `ApiPojoStandardGuardTest` enforces the mechanical rules.

## Layout

```text
com.gsl.api
├── core                 ApiClient (transport, auth spec, logging), Endpoint, Host, QueryParams, ApiEnvelopeBase, session/auth strategies
├── common               transport-neutral types shared by every platform (PartyKind, PartyClassRef, ...)
├── webapi
│   ├── WebApiEndpoints  every path, grouped per domain, as Endpoint(Host, path)
│   ├── constants        <Domain>Defaults: stable protocol/UI constants, never environment values
│   ├── factory          <Domain>RequestFactory: valid default bodies and query strings, no HTTP, stateless
│   ├── model.request.<domain>   request bodies and query POJOs
│   ├── model.response.<domain>  response POJOs (envelope + typed result)
│   └── client           HTTP-only clients added since the standard (older clients still live in com.gsl.api.client)
├── publicapi            same layout, filled from the PUBLICAPI contract (auth is in place)
├── client               the per-domain clients (one method per endpoint)
└── service (com.gsl.service)   workflows: find-or-create, "with defaults", retries on a business rule
```

## Rules

1. **Request and response JSON are POJOs.** Lombok, `@JsonProperty` for the exact wire name, wrapper types where the API sends null. Bodies that
   carry nulls on the wire use `@JsonInclude(ALWAYS)`; query POJOs use `NON_NULL` and are turned into parameters with `QueryParams.toMap`.
2. **Endpoints live in `WebApiEndpoints`.** No `"/Some/Path"` literal in a client. The base URI, API prefix, login path and every limit come from
   `ApiConfig`, never from code.
3. **Constants are named.** A value that is the same everywhere (menu short code, site type, grant type) is in `<Domain>Defaults`. A value that
   differs per environment is configuration. A value a scenario chooses is a factory parameter.
4. **Factories build requests, clients send them, services decide.** A client method is one HTTP call. Anything that threads responses into the
   next request, searches, retries or falls back is a service taking the client by constructor, so it can be unit-tested with a fake.
5. **Responses are typed.** Read `result` through a response POJO (`bodyAs`), not through `jsonPath()` navigation. Scalars use
   `BooleanResultResponse` / `StringResultResponse`. Auth responses tolerate both key spellings with `@JsonAlias`.
6. **Retry only on transport.** Status 0 or 5xx, or an explicit "unsupported". Never on a 4xx, and never after a create succeeded.
7. **No hidden state.** DTOs are created per call; factories are stateless; anything shared (a cached token, a reservation) is thread-safe and named.
8. **Secrets stay out of the repo and out of logs.** Passwords and client secrets are excluded from `toString`; tokens are redacted in the report.

## Adding an endpoint

1. Capture one real request and response (HAR or Postman) into `src/test/resources/har-samples/<domain>/`.
2. Add the `Endpoint` to `WebApiEndpoints` (or the PUBLICAPI registry) and any new constants to `<Domain>Defaults`.
3. Write the request/response POJOs and a factory method that builds the default valid request.
4. Add one client method (`post(Endpoint, body, ResponseType.class)` or `getRawQuery(Endpoint, queryPojo)`).
5. Put the workflow, if any, in a service.
6. Tests, all running with `-Denv=clone-staging`: a wire test (`WireAssert.sameJson(pojo, sample)`) proving the POJO serialises to the sample, a
   stub-server client test (`StubApiServer`), and a service test with a fake client.

## What the guard allows today

`ApiPojoStandardGuardTest.BASELINE` lists the remaining exceptions and their reason (lookup rows whose columns differ per master, the vendor and
site records that are read, patched and written back, per-table audit rows, two paging totals). The count of a file may only go down; lower the
baseline in the same change that removes a violation. A new client starts with no exceptions.

## Generated data

Test data comes from `FakerContext` (per-thread, seeded, region and locale from configuration), so a failing case can be replayed from its seed and
scenario id. Coverage is declared the way the Finance voucher UI tests do it: an enum of scenarios, a fixture factory per scenario, a predicate that
states what must hold, and a coverage catalog.
