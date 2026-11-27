# Payload and Schema Guide

> Principle: construct payloads from scenario inputs and business rules through factories and mappers. Do not duplicate whole JSON files per combination.

POJO rules (`@JsonProperty`, `@JsonInclude`, no raw JSON strings, Lombok) are in [../conventions/api-pojo-standard.md](../conventions/api-pojo-standard.md). Schema validation design is in [../conventions/api-schema-contract-phase0.md](../conventions/api-schema-contract-phase0.md).

> **Stale note:** §8 of `api-schema-contract-phase0.md` says AR and GV have no API run-mode tests. They now exist (`ArVoucherCreateApiTest`, `GeneralVoucherApiTest`). Schema validation is wired only into the AP API tests. The same doc says the TDS request path has not run live with schema validation.

## 1. Construction pipeline
1. **Test data** (names, scenario type) — e.g. `MergedFinanceApVoucherData`.
2. **Mapper** (`com.gsl.api.integration.ApVoucherApiRequestMapper`, `ArVoucherApiRequestMapper`, `GeneralVoucherApiRequestMapper`) resolves names to codes (ledger, sub-ledger, site, doc scheme, cheque book). Anything not offered to the API user becomes a visible skip, not a silent default.
3. **Factory** (`com.gsl.api.webapi.factory.ApVoucherRequestFactory`, etc.) builds a valid default body; stateless, no HTTP.
4. **Constants** in `webapi/constants/<Domain>Defaults`; environment values from `ApiConfig`.
5. **Client** posts the POJO.

## 2. Business-rule-driven fields (AP example)
| Rule | Fields |
|---|---|
| Advance (`onAccount=true`) | `apVoucherAdjustmentDetail = null` |
| Document payment (`onAccount=false`) | adjustment array with `docCode`, `documentType`, `actualAmount`, `adjustedAmount`; server refuses otherwise ("Document adjustment is mandatory for non advance type payment voucher") |
| TDS (`deductTDS=true`) | `tdsTypeCode`, `tdsRate`, `tdsAppAmt`, `tdsAmt`, `tdsGrossAmt`, `tdsRoundOffAmt`, `netPayable`, `autoCreatedJournalDocSchemeCode` (resolved from TDS journal menu doc scheme); otherwise all null. Rounding via `api.pending.tdsRoundoff` |
| Adjustment method | Select Document / FIFO / Reference-Site-wise FIFO (mapper scenarios `ADVANCE_NO_TDS`, `ADVANCE_TDS`, `DOC_SELECT`, FIFO, reference-site FIFO, refusal) |
| Payment mode | `"H"` cash, `"C"` bank (`sourceType` B/C) — per schema draft, TODO(verify) |
| Ledger-dependent (GV) | `GlLineType`: Type1 none, Type2 site only, Type3 site + sub-ledger (from `fingl.slapp`/`fingl.costapp`); Site=No with SubLedger=Yes unsupported; Expense/Income ledgers always site applicable |
| Cheque | `ChequeBookApiClient`, `ApiChequeResolver`; leaf held by a voucher counts as in use; cash cannot be post-dated; NEFT/RTGS instrument date ≤ entry date |
| Voucher date | validated with `POST .../validations/voucherdate` (`OldYCODE`); see `AccountingPeriodResolver` |

## 3. Null vs omitted vs empty
Use `@JsonInclude(NON_NULL)` by default; some AP fields must be explicit `null` (advance adjustment detail, TDS fields) — keep the POJO type nullable and set null deliberately. Do not send empty strings for codes. TODO(verify): per-field list of "explicit null required" fields.

## 4. Schemas
- Location: `src/test/resources/api-schemas/<METHOD>_<path>.{request,response}.schema.json` — 28 promoted files plus `draft/` and `samples/`; `*.response.refusal.schema.json` for create AP, rootview and token.
- Engine: `com.gsl.api.validator.schema.ApiSchemaValidator` (+ `SchemaRule`, `SchemaRuleWalker`, `SchemaCheck`, `SchemaCallResult`, `SchemaValidationLog`) using `com.networknt:json-schema-validator`; hooked through `ApiCallReportLogger`.
- Coverage: AP is the only covered flow; `POST /WebAPI/token` has no schema.
- HAR samples for new endpoints: `src/test/resources/har-samples/{approval,chequebook,docscheme,party,serviceinvoice,tds,voucher}`.
- Promote a schema from `draft/` only after a live capture; keep refusal schemas separate from success schemas.

## 5. Versioning
No explicit API versioning in clients; endpoint paths are in `WebApiEndpoints`. A change in `k6` scripts is detected by `K6ContractTest` (drift between `performance/k6` and Java provisioners).

## 5a. Getting the sample
Samples come from a one-time UI recording of the action (and of the other masters' lookups it needs), sanitized before storing; never from a screenshot. Process, sanitizing rules, catalogue and re-discovery triggers: [UI_DISCOVERED_API_WORKFLOW](UI_DISCOVERED_API_WORKFLOW.md).

## 6. New payload checklist
POJO with annotations → factory default → mapper rule → endpoint constant → schema draft from HAR → unit test (see `ApVoucherCreateRequestJsonUnitTest`-style tests in `src/test/java/com/tests/API/`) → live run with `validation.api.level=REPORT_ONLY` first.

## Source of Truth
`com.gsl.api.webapi.factory.*`, `com.gsl.api.integration.*RequestMapper`, `com.gsl.api.validator.schema.*`, `src/test/resources/api-schemas/`, conventions docs.

## Status
Partially Verified (schema count and rules from exploration; per-field null rules not verified).

## Last Reviewed
2026-11-19

## Known Gaps
- Per-field explicit-null list missing.
- Payment-mode codes come from a draft schema.
- TDS request path unvalidated live with schema validation.
