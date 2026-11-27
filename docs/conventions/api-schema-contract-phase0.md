# API schema validation — Phase 0 contract discovery (AP Voucher API test)

Status: **DRAFT for review. Nothing here is enforced yet.** Follows `ginesys-dynamic-json-payload-architecture.md` §17 Phase 0 / §18.

## 1. Where the facts come from

| Item | Value |
|---|---|
| Source run | `reports/runs/20261113_173647/index.html` (clone-stage-ideal, Nov 13) |
| Captured | 15 distinct endpoints, 11 successful `POST /Finance/api/vouchers/ap` creates (advance, document-adjust, TDS, cash/bank variants) |
| Extraction | `tools/api-schema-phase0/extract_samples.py` (pulls Payload/Response blocks out of the report), `infer_schemas.py` (merges samples into drafts) |
| Drafts | `src/test/resources/api-schemas/draft/<METHOD>_<path>.{request,response}.draft.schema.json` |

Limits of this evidence — read before trusting the drafts:
- The report trims big bodies (first 5 array items, `[... N more items trimmed ...]`); the inferrer ignores those markers, so arrays are typed from the 5 shown items only.
- Everything is **observed behaviour of a passing run**, not the API specification. "Required" in a draft = present in 100% of samples, which is not the same as "the API requires it".
- A field that was `null` in every sample has no known type (shown as `null`). Do not enforce a type on it.
- `POST /WebAPI/token` is **not** covered: that run logged token bodies as redacted table rows, not JSON. The new format (collapsible Payload/Response) will give samples after the next run.

## 2. Findings that shape the design

1. **Common response envelope** (every endpoint): `status` (int, 0 ok / 1 error seen), `timestamp` (string), `message` (string), `result`, `dataVersion` (int or null), `error` (null or object), `success` (boolean). One shared `$defs/envelope` is justified.
2. **`result` is not one shape** — it is the thing each endpoint varies:
   - list lookups: object `{totalCount, totalItem, items[], success, error}` (sites, doc schemes, cash/bank ledgers, sub-ledgers, vendors, TDS)
   - pending documents: `{totalRecords, pageCount, currentPage, items[]}` (different counters than the lookups)
   - user sites: `{sites[]}`
   - create: `{docScheme, code}`
   - voucher-date validation: **boolean** `true`
   - rootview: object, or **`null` with `success:false`, `status:1`** and an `error{code,message,innerError}` object when the voucher is not found
   So the envelope schema must allow `result` per endpoint, and failure responses need their own branch (`success:false` ⇒ `error` is an object, `result` may be null).
3. **Nulls, not omissions.** Every inapplicable field is sent as an explicit JSON `null` (e.g. `tdsRate`, `tdsTypeCode`, `bookCode`, `instrumentNumber`, `apVoucherAdjustmentDetail`) and the API accepted all 11 creates. Whether *omitting* them is also accepted was never tested.
4. **Conditional request structure actually observed (11 creates):**

   | Condition | Observed |
   |---|---|
   | `onAccount = true` (advance) | `apVoucherDetail[0].apVoucherAdjustmentDetail = null` |
   | `onAccount = false` (document payment) | `apVoucherAdjustmentDetail` = array with ≥ 1 item (`docCode`, `documentType`, `actualAmount`, `adjustedAmount`, cash-discount fields) |
   | `deductTDS = true` | `tdsTypeCode`, `tdsRate`, `tdsAppAmt`, `tdsAmt`, `tdsGrossAmt`, `tdsRoundOffAmt`, `netPayable` populated **and** `autoCreatedJournalDocSchemeCode` non-null (171) |
   | `deductTDS = false` | all TDS fields null, `autoCreatedJournalDocSchemeCode` null |
   | Cash ledger | `paymentMode = "H"`; Bank ledger `"C"` |
   | `remarks` | string or null (both accepted) |
   Only 1 of 11 creates was a TDS case — the TDS branch is thin evidence.
5. **Ledger applicability flags are not in this data.** On `GET /ledgers/cashbankledgers`, `siteApplicable` and `subLedgerApplicable` (and their `*Display`) are **always null**, and no General Voucher ledger lookup is in this run. The "sub-ledger applicable / site applicable" conditions from the architecture document therefore **cannot be drawn from AP samples**; they need GV ledger-lookup samples (see §4, question 5).
6. **Lookup item types have small enums worth checking** (observed values): cash/bank `sourceType` ∈ {B, C}; `type` ∈ {A, L}; sub-ledger `tdsApp` ∈ {YES, NO}, `classType` ∈ {D, J, O, S}; doc scheme `manual` = N; document status `P`/`U`; pending docs `entype` ∈ {JDT, JMD, VDP}, `debit_Credit` ∈ {C, D}. Enum checks should be a *Data type/Enum* rule row, flagged "observed, not specified".
7. **Inconsistent naming across endpoints** (matters for per-endpoint schemas, not for a shared one): `slCode` (lookups) vs `slid`/`slname` (vendor master) vs `subLedgerCode` (create request); `glCode` vs `ledgerCode`; `doccode` vs `docCode`; `Files` vs `files`. Schemas must be exact-case per endpoint.

## 3. Draft schema inventory (all in `api-schemas/draft/`)

AP-flow endpoints with request + response drafts: `docnumberschemes`, `ledgers/cashbankledgers`, `sites`, `subledgers`, `tdssection/tdsname`, `DocumentAdjustments/apvoucher`, `documentAdjustments` (POST), `vouchers/ap` (create), `vouchers/ap/validations/voucherdate`, `vouchers/ap/revert`, `vouchers/apvouchers/rootview`, `UserRolePolicy/GetAllSiteForAUser`, `VendorMaster/GetVendors`, `udf/GetUDFMetaData`.
They list `required` = always present in samples, `x-observedValues` for small value sets, union types such as `["integer","null"]` where both were seen. They are **not** wired to any test.

## 4. Decision table (document §18) — needs your answer before enforcement

| # | Decision | Evidence | Needs |
|---|---|---|---|
| 1 | Advance = No/Yes → adjustment section | advance sends `apVoucherAdjustmentDetail: null`; document payment sends an array. Never tested omitted | Confirm: is `null` the contract, or is omission also valid? |
| 2 | TDS = No → TDS fields | sent as explicit `null` (+ `deductTDS:false`) | Same: null vs omit; is `autoCreatedJournalDocSchemeCode` required only when TDS? |
| 3 | Sub-ledger / site applicable = No → property | **no evidence** (flags null in AP data) | GV sample, see 5 |
| 4 | API rejects unexpected values (e.g. adjustments on an advance)? | not observed — this run has no refused create (every create returned `success:true`) | Run the `NEG_*` AP refusal scenarios; their response bodies become the evidence |
| 5 | GV ledger flags | none | Capture `GET` ledger lookup + a GV create for each of the 4 sub-ledger × site combinations (run the GV API test, now that bodies are collapsible) |
| 6 | Multi-line vouchers: flags per line? | all AP samples have exactly one `apVoucherDetail` row | A multi-line sample |
| 7 | Scope of flags (tenant/company/ledger) | single tenant sampled | Your call; schema stays tenant-neutral, business validator does lookups |
| 8 | Which response checks are blocking vs informational | — | Proposal: structure/required/type on the create + rootview = blocking; lookup envelopes = blocking on envelope only, item fields informational until reviewed |

## 4a. Answers recorded (2026-11-17)

| Row | Answer | Consequence |
|---|---|---|
| 1 Advance null vs omit | Not sure — test it | Build an omit-probe (below); until its result is in, the request schema accepts **only** what we send today (explicit `null`) and flags omission as unverified |
| 2 TDS null vs omit | Not sure — test it | Same probe, TDS-off payload with the TDS fields omitted |
| 4 Rejection of inapplicable data | Unknown — capture it | Run the `NEG_*` AP refusal scenarios, plus a probe sending adjustments on an advance; record the refusal envelope (`success:false`, `error{code,message,innerError}`) |
| 8 Strictness | **Everything blocking** | Every schema rule failure fails the test. Risk to manage: enum lists and lookup item fields are *observed-only*; a legitimate new value (a new `classType`, `entype`) would fail a test. Mitigation: enum rules are listed in the report as "observed set" so a failure is readable, and the list lives in the schema file, not in code, so widening it is a one-line change |

Probe design (not run yet): each probe is a normal AP create against the test environment with exactly one deliberate difference — (a) advance with `apVoucherAdjustmentDetail` omitted, (b) no-TDS with all TDS fields and `autoCreatedJournalDocSchemeCode` omitted, (c) advance carrying an adjustment array. Each records HTTP status, `success`, `message`, `error`. (a) and (b) create vouchers when accepted, like any API-mode create test.

## 5. Recommended next steps

1. You review §2 and answer §4 (1, 2, 4, 8 are answerable now).
2. Capture the missing samples: token (next run, new format), refusal responses (`NEG_*` AP scenarios), GV ledger lookup + create for the four sub-ledger/site combinations.
3. Promote reviewed drafts from `draft/` to `api-schemas/` and implement Phase 1 (`PayloadContext`, rules, validators, "Schema Validation" report section) as in the plan.

## 6. Implemented (2026-11-17) — Phase 1 for the AP API test

- Schemas in force: `src/test/resources/api-schemas/<METHOD>_<path>.<request|response>.schema.json` (28 files, promoted from the drafts by `tools/api-schema-phase0/promote_schemas.py`; `draft/` keeps the raw inferred versions). The create-request schema additionally holds hand-written conditional rules (On Account / TDS); the promote script never overwrites it.
- Engine: `com.gsl.api.validator.schema` (`ApiSchemaValidator`, `SchemaValidationLog`, rule model). One hook in `ApiCallReportLogger` sees every call, so all calls of the AP test are validated, request and response; a call with no schema is listed as NOT COVERED.
- Level: `validation.api.level` (BLOCKING default). Enum value sets are DETAIL severity; everything else CORE.
- Report: "Schema Validation (API)" step in `ApVoucherApiTest` — context table, per-call summary, and a collapsible table of every rule verified per call side. Blocking failures are added to the test's soft assertions.
- Refusal (`NEG_*`) scenarios are validated too: lookups use the normal schemas; the refused create's request is checked against the request schema with its differences shown as EXPECTED (they are what the scenario spoiled, never failures); its response must match `POST_Finance_api_vouchers_ap.response.refusal.schema.json` (`success` false, `error{code,message}`). **That refusal schema is built from the rootview not-found error shape only** - confirm it on the first real `NEG_*` run; a different real body (e.g. an HTTP 400 problem document) will fail it and tell us the true shape.
- Not validated: the token calls (no schema yet).
- Unit tests: `ApiSchemaValidatorUnitTest` (real captured payloads pass; broken copies fail at the right path / rule type / level).
- Not yet done: a live run of the AP API test with the schema step. Expect first-run findings: schemas come from one run's samples, so a field that is sometimes absent but was present in all samples will fail as Required.

## 7. First live run of the NEG scenarios (run 20261117_130617) - findings and fixes

Schema validation ran on all 12 NEG scenarios (6 skipped by design: client-side/not built; 4 refusals, 2 positive boundary creates). It found real contract facts the Nov-13 samples could not show:

| Finding | Fix |
|---|---|
| A refused create answers with **PascalCase** keys and **no `success` key**: `{"Status":1,"Timestamp","Message":"System was unable to process your request due to an internal error!!","Result":null,"DataVersion":null,"Error":{"Code":"system_error","Message":"<reason>","Target":"","Detail":null,"InnerError":{"ErrorCode":null,"UserMessage":"<reason>"}}}`. A successful create is camelCase. Reasons seen: `'cashBankGL' cannot be null.`, `Net Amount cannot be 0.`, `Amount cannot be 0 or negative.`, `Document adjustment is mandatory for non advance type payment voucher...` | Refusal schema rewritten to this shape; refusal detection now also recognises a non-zero Status and an Error object (HTTP was not an error code) |
| A successful create's `result` also carries `"message": null` (not seen on Nov 13) | allowed (extra fields are not forbidden) |
| `GetAllSiteForAUser` `result.sites[].ou.address` and `sites` `blockFin` are sometimes null; the type inferred from the few trimmed samples said string | response item fields now accept null (requests stay strict) |
| `subledgers` `classType` has more codes than the 6 seen | open code sets are no longer enums: only closed sets stay (sourceType, tdsApp, manual, debit_Credit, ...); `documentStatus`/`paymentMode` stay enums on our own request only |

Lesson recorded: a schema inferred from report samples is a starting point - nullability and value sets need live data. Expect further small findings on other endpoints/scenarios (e.g. TDS, document adjustment) the same way.

Re-run after the fixes (run 20261117_132523): 12 tests, 0 failures, 6 passed, 6 skipped by design. All 4 refused creates matched the refusal schema (19 of 19 rules). In 5 of the 6 create requests the spoil is invisible to the schema (e.g. `cashBankGLCode: 0`, `amount: 0` are valid integers/numbers) - those are server-side business rules, which is exactly what the refusal asserts; only the empty-line-list spoil showed as 1 EXPECTED difference. No schema failures on any lookup call.

## 8. AP mandatory API suite with schema validation (run 20261117_135654)

`-Pap-mandatory -Dfw.type=API` (clone-staging, DB data): 11 tests, **0 failures, 3 skipped**, 0 schema findings.
- Passed: advance no-TDS, FIFO, reference-site FIFO, select-document (1 of 3 rows), revert x2, delete x2 - so the document-adjustment lookups/requests, revert and delete calls are covered live.
- Skipped (data, not schema): advance-with-TDS (the vendor picked is not TDS-applicable in the lookup); 2 select-document rows (documents no longer pending). **The TDS request path therefore has not run live with schema validation**; it is covered by the unit test on the Nov-13 TDS sample only.
- `ApVoucherLifecycleApiTest` (revert, delete) now takes part: delete is begun as a refusal scenario because it ends with an expected "voucher not found" read (`GET .../rootview.response.refusal.schema.json`).
- Added `DELETE /Finance/api/vouchers/ap` request/response schemas (from 2 samples, envelope-level required only).
- Still NOT COVERED: `POST /WebAPI/token` (the redacted-body calls; schema to be added once a collapsible-format sample exists - the next run provides it).
- AR and GV have **no API run-mode tests** (only `testdata.source=API` data gathering inside UI tests), so there is no AR/GV API test to run with schema validation.
