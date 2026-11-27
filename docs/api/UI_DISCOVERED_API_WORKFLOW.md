# UI-Discovered API Workflow (UI once -> collect API calls -> run via API)

How this framework gets its API calls: the **first time** a feature is automated the **UI is driven once** and the API calls it makes are **collected**; later runs (data backfill, pre-created records, lookups, WEBAPI tests) use those calls. When the payload needs data that belongs to **another master**, that master's UI is browsed (with collection on) to find the call that returns it. This is the process behind the existing `har-samples`, the `*ApiClient` Javadoc that cites `...har` files, and `testdata.source=API`.

## 1. The three phases
| Phase | What happens | Output |
|---|---|---|
| 1. Discover | Drive the feature once through the UI with a recorder on (browser DevTools "Save as HAR" or the framework's in-run capture); perform the exact business action (create, edit, delete, revert, approve) | A HAR (full, **never committed**) |
| 2. Codify | Strip the HAR down to one sanitized request/response per call, then build the endpoint -> POJO -> factory -> client -> schema -> test chain | `har-samples/<domain>/*.json`, `WebApiEndpoints` entry, POJOs, factory, client method, schema, wire test |
| 3. Run via API | Tests and backfill call the codified client; the UI is used only where the test is about the UI | `testdata.source=API`, pre-created records, WEBAPI/PUBLICAPI tests |

Evidence in the repo (read 2026-11-25): `src/test/resources/har-samples/{approval,chequebook,docscheme,party,serviceinvoice,tds,voucher}` hold trimmed request/response JSON; client and model Javadoc cites the source capture, e.g. `LedgerApiClient` -> `CreateExpenseNotSiteApplicable...har`, `SubLedgerOthersApiClient` -> `CreateSubLedgerOthers_stage-ideal...har`, `ApVoucherApiClient` -> `CreateAPVoucherCustomerAdvanceTDS_...har`, `AuditLogApiClient` -> `Audit*.har`. The full `.har` files themselves are not in the repo (`TODO(verify)` where they are kept).

## 2. Phase 1 - discover (first time only)
1. **Check first.** Look in `WebApiEndpoints`, `src/main/java/com/gsl/api/client`, `har-samples` and [API_ENDPOINT_COVERAGE](../coverage/API_ENDPOINT_COVERAGE.md). If the endpoint already exists, **do not re-discover**; use it.
2. **Record on the same host as the UI** (UI and API host must match, otherwise data lands in a different tenant/DB; see memory note on host mismatch). Use a test user, never a real one.
3. **Two ways to record:**
   - *Browser HAR* (recommended for discovery): open DevTools, Network, tick "Preserve log", run the one business action, export HAR with content.
   - *Framework capture* (existing, `com.gsl.network`): `enable.network.logs=true`, `network.capture.body=true`, optionally `network.capture.url.filter` (substring/regex) to keep only API calls; `HarFileGenerator` can write a HAR (today used for failure diagnostics). Defaults are off, bodies off; `TODO(verify)` that a passing run can be exported for discovery (`network.capture.failed.only`, `network.capture.pass.show.all`).
4. Perform **only** the action under discovery plus the lookups it triggers; a clean recording makes the codify step short.

## 3. Phase 2 - codify
Follow [API_CLIENT_STANDARDS](API_CLIENT_STANDARDS.md) and [api-pojo-standard](../conventions/api-pojo-standard.md) "Adding an endpoint" (use the `api-endpoint-builder` agent):
1. **Sanitize before anything is stored:** remove `Authorization`, cookies, tokens (`access_token`, `access_token2`), passwords and user ids; replace session-specific values (document numbers, ids created by the recording, timestamps) with defaults. Raw captures contain unredacted headers (see [SECURITY](../SECURITY.md)); a raw HAR never goes into git, docs, prompts or tickets.
2. Save the trimmed pair under `src/test/resources/har-samples/<domain>/<action>-request.json|-response.json`.
3. Register the path in `WebApiEndpoints` (no literals in clients), write POJOs (no `Map`/raw JSON), a stateless factory with the default valid body, one client method per call, a schema draft, and the wire test (`WireAssert.sameJson(pojo, sample)`).
4. In the client Javadoc state **what recording confirmed it** (file name, `classType`/flags used, date) so the next agent can judge drift.
5. Dependencies of the payload go into the catalogue (section 5).

## 4. Phase 3 - run via API
Use the codified client for: reference/lookup data and unique ids for a UI test (`testdata.source=API`, run mode stays UI), pre-created records (backfill, fixtures for Edit/Delete/Revert), and WEBAPI/PUBLICAPI tests. Data source, run mode and validation remain three separate switches. A mode left throwing `UnsupportedOperationException` is an open gap ([NEW_TEST_FROM_SCRATCH_GUIDE](../ai/NEW_TEST_FROM_SCRATCH_GUIDE.md) Step 6c). Live-validate a new payload with `validation.api.level=REPORT_ONLY` first.

Bulk creation of the same records through k6 is part of Phase 3: see [K6_BULK_GENERATION_PARITY_GUIDE](K6_BULK_GENERATION_PARITY_GUIDE.md).

## 5. Browsing other masters to get the calls a payload needs
A create body references ids (ledger, sub-ledger, site, trade group, purchase term, tax region, doc scheme, class type, UDF metadata ...). The framework does not guess them:
1. List every id/code the body needs (from the sample).
2. For each, find where the UI gets it: the combo/lookup/list on the **owning master's screen** (the same field the user picks from).
3. If a client call for it exists, reuse it. If not, open that master's UI (or the screen that hosts the combo) **with capture on**, open the combo or list, and record the call that fills it; codify it as a small lookup client method + result POJO (e.g. `SiteLookupResult`, `SubledgerClassLookupResult`, `TdsSectionLookupResult` came from exactly this).
4. Record the chain in the catalogue table (below) and feed it into the data source (API mode) so values are looked up at run time, never hard-coded.

Catalogue row template (keep next to the client or in the module doc):
| Business action | Endpoint (`WebApiEndpoints`) | Needs (field -> lookup endpoint) | Source recording | Status | Last verified |
|---|---|---|---|---|---|
| e.g. Create Sub-Ledger Others | `...` | class -> `SubledgerClassLookup` (`classType=O`); GL -> `...` | `har-samples/party/...` | Codified | date |

## 6. When to re-discover
How drift is detected and shown to the user (new/missing/changed parameters): [API_CONTRACT_DRIFT_GUIDE](API_CONTRACT_DRIFT_GUIDE.md).
- A live call returns 4xx/5xx or fails its schema where it passed before (contract drift): record the same action again, diff against the stored sample and update POJO/factory/schema/`Last verified`.
- A new field appears in the screen (UI added a combo): record again, add the field to the POJO only if the test consumes it (no dead fields).
- A new tenant/env behaves differently (feature flags): record per env, keep env differences in config, not code.

## 7. Rules
- Discovery is a **one-time, deliberate** step per feature, not part of every run; the framework must not depend on a recording being present at run time.
- Never fabricate an endpoint or body from a screenshot; always from a real recording.
- No secrets or real customer data in any stored sample; use test data.
- Keep the discovery run native-UI ([PAGE_COMPONENT_OBJECT_GUIDE](../ui/PAGE_COMPONENT_OBJECT_GUIDE.md) 4a): do not drive the page with `Ext.*` calls, they can change which calls are made.
- Generic mechanics stay generic (capture/HAR in `com.gsl.network`, clients in `com.gsl.api.client`); domain meaning stays in the domain package ([utility-layering](../conventions/utility-layering.md)).
- The Fiddler MCP server (configured but failing to connect on 2026-11-25: ECONNREFUSED) is optional; DevTools HAR does the same job.

## 8. Current state vs proposed
| Item | State |
|---|---|
| Trimmed HAR samples per domain, clients citing recordings | Exists |
| In-run network capture + `HarFileGenerator` | Exists (diagnostics; off by default) |
| Derivation tooling (HAR -> POJO/endpoint skeleton), central catalogue file, "discovery mode" switch | Proposed, not found in code (`TODO(verify)`: HAR provisioner / API catalogue from the db-optional plan, Part F) |
| Lookup clients for dependencies | Partial (ledger/site, sub-ledger class, TDS section, UDF metadata, doc scheme); Vendor API data source still throws on purpose |

## Source of Truth
`src/main/java/com/gsl/network/*`, `NetworkConfig`, `src/test/resources/har-samples/`, `com.gsl.api.client.*` Javadoc, `WebApiEndpoints`, [api-pojo-standard](../conventions/api-pojo-standard.md).

## Status
Partially Verified (process inferred from sample folders, Javadoc citations and capture classes; no discovery run executed in this task).

## Last Reviewed
2026-11-25

## Known Gaps
Location of the full HAR files; whether passing runs can export HAR for discovery; no catalogue file or derivation tooling; per-master lookup coverage for Customer/Channel/Employee/Item is unverified.
