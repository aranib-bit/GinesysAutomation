# API Contract Drift: detecting and alerting new / changed / removed parameters

The API counterpart of the UI [DROPDOWN_OPTION_CONTRACT_GUIDE](../ui/DROPDOWN_OPTION_CONTRACT_GUIDE.md): when the application adds, removes or changes a field in an API **request or response**, the framework must notice and tell the user, not ignore it.

## 1. What is detected today (read from code 2026-11-25)
| Change in the application | Detected today? | By what |
|---|---|---|
| Response field **removed** or now missing | Yes | `ApiSchemaValidator` rule `Required` (schemas under `src/test/resources/api-schemas/`), reported as a failed check |
| Response field **type changed** | Yes | schema rule `Data type` |
| Response **enum / value set** gained or lost a value | Partly | schema rule `Enum / value set` (severity DETAIL, so only a warning at `validation.api.level=STAGED`) |
| Response gained a **new field** | **No** | Schemas set no `additionalProperties` (0 of the schema files), so JSON Schema allows extras; response POJOs are `@JsonIgnoreProperties(ignoreUnknown = true)` (80 classes). The new field is silently dropped |
| Request needs a new **required** parameter | Indirectly | the call comes back 4xx/refusal; the refusal schema and the report show it, but nothing says "contract drift" |
| Request gained a new **optional** parameter | No | our POJO simply never sends it |
| Endpoint path/verb changed | Indirectly | 404/405 or status 0 |

So the gap to close is **new fields** (response) and **explaining refusals** (request).

## 2. The rule
Every API call the framework makes has a **contract** = the sanitized sample (`har-samples/<domain>`) + schema + POJO. At run time the actual response is compared with that contract in **both directions**, and every difference becomes a visible report row with a drift type:
| Drift type | Meaning | Default severity |
|---|---|---|
| `NEW_IN_RESPONSE` | actual JSON has a key path not in the schema/POJO (proposed check) | DETAIL (warning); CORE for fields the test consumes |
| `MISSING_IN_RESPONSE` | a key in the contract is absent (existing `Required` rule) | CORE |
| `TYPE_CHANGED` | value kind differs (existing `Data type` rule) | CORE |
| `ENUM_VALUE_CHANGED` | new or missing value in a fixed set (existing `Enum` rule) | DETAIL |
| `REQUEST_REJECTED` | call refused (4xx/refusal body) -> likely a new required request parameter or a changed rule (proposed classification using the refusal body text) | CORE |

Never relax by ignoring: a new field is an event to triage, not noise to suppress, and never raise a threshold or switch to `REPORT_ONLY` to make it go away (AGENTS.md hard rule: no threshold masking).

## 3. Proposed design (not implemented)
1. **`NEW_IN_RESPONSE` check:** in `ApiSchemaValidator`/`SchemaRuleWalker`, walk the actual response and collect key paths (arrays normalised to `[]`); subtract the paths the schema knows (properties, including those under conditionals); emit one `SchemaCheck` row per new path or one grouped row `NEW_IN_RESPONSE: a.b, c.d`, with severity per the table, routed through the existing `ApiValidationLevel.blocks(severity)` so `validation.api.level` keeps working. A proposed key `validation.api.newfields=WARN|FAIL` (default WARN) lets the team choose whether new fields fail the build; it must not be used to hide them.
2. **Contract registry for samples:** a unit test (`-Denv=clone-staging`, offline) that loads each sample in `har-samples` and its schema and asserts they agree, so a sample updated after re-recording but not the schema is caught before a run.
3. **Request side:** when a call returns 4xx, classify as `REQUEST_REJECTED` (new RootCause category, `RootCauseClassifier`, text from the refusal body) and show the request body next to the refusal so the missing parameter is obvious; for non-4xx drift use the discovery smoke below.
4. **Discovery smoke (periodic, per environment):** re-record the one business action through the UI ([UI_DISCOVERED_API_WORKFLOW](UI_DISCOVERED_API_WORKFLOW.md) section 2) and diff the recorded request/response key paths against the stored sample. This is the only way to see a new *optional request* parameter. Output: `NEW_IN_REQUEST`, `MISSING_IN_REQUEST`, `NEW_IN_RESPONSE` per call. A fast profile can run it nightly (proposed; needs a recorder-driven run and sanitizing, `TODO(verify)` feasibility with the in-run capture).
5. **Where the alert shows up:** (a) the report: API Validation table in Actual Results (FAIL/WARN rows via `ApiValidationReporter`/`SchemaValidationLog`) plus a summary card line; (b) test fails or turns unstable per `validation.api.level` (Jenkins JUnit trend; surefire has `testFailureIgnore=true`, so the build is UNSTABLE rather than failed); (c) root cause category in the failure bundle; (d) **proposed** `reports/runs/<runId>/api-drift.json` with `{call, driftType, paths, env}`; (e) **proposed** Jenkins `post { unstable { emailext/slack } }`. No email/Slack step exists today and needs an owner decision and credentials.
6. **Registry guard:** a reflection/unit test that every `*ApiClient` call has a schema or an explicit "no schema" entry, so a new call cannot skip the contract.

## 4. What to do when the alert fires
| Alert | Action |
|---|---|
| `NEW_IN_RESPONSE` on a field the test does not use | Add it to the schema (and POJO only if consumed; no dead fields), update the sample and `Last verified`, rerun the failed scenario |
| `NEW_IN_RESPONSE` on a field the test should check | Add a CORE rule + validator/Actual Results assertion |
| `MISSING_IN_RESPONSE` / `TYPE_CHANGED` | Confirm with the application owner (defect vs intended); if intended, re-record, update sample/schema/POJO/factory |
| `REQUEST_REJECTED` with a new required parameter | Re-discover the call via the UI ([UI_DISCOVERED_API_WORKFLOW](UI_DISCOVERED_API_WORKFLOW.md) section 6), add the field to the request POJO and factory default, update sample and wire test |
| Accepted but unfixed | Record as a known issue with a defect id (same idea as `UiKnownIssue`); the row stays amber until resolved |

## 5. Rules
- Detection is based on the contract (schema/sample), not on string matching in tests; generic walking logic stays in `com.gsl.api.validator.schema`, domain meaning in the domain client/validator ([utility-layering](../conventions/utility-layering.md)).
- Soft by default so one drift does not hide others; surfaced at the end like the other validations.
- Secrets never appear in drift rows (reuse the redaction used by `ApiCallReportLogger`).
- `validation.api.enabled=no` turns the check off, and the report must say so ("not checked"), never imply a pass.

## Source of Truth
`com.gsl.api.validator.schema.*` (`ApiSchemaValidator`, `SchemaRule`, `SchemaRuleWalker`, `SchemaCheck`), `com.gsl.validation.ApiValidationLevel`, `FrameworkConfig` (`validation.api.enabled`, `validation.api.level`), `src/test/resources/api-schemas/`, `har-samples/`.

## Status
Partially Verified: the "detected today" table was read from code and schema files; every drift check listed as proposed is not implemented.

## Last Reviewed
2026-11-25

## Known Gaps
No new-field detection, no request-side drift classification, no drift file or notification step; schemas exist only for AP and a few lookups (see [API_ENDPOINT_COVERAGE](../coverage/API_ENDPOINT_COVERAGE.md)); whether `SchemaRuleWalker` can enumerate the schema's known paths for the subtraction is `TODO(verify)`.
