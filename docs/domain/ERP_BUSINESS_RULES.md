# ERP Business Rules (Finance, cross-module)

Rules the automation depends on. They are extracted from code, Javadoc and project notes, not from product specifications. When a rule matters for a new test, confirm it against the live app or the business-use-case document supplied with the task.

## 1. Document lifecycle (summary)
- Posting state is `finpost.release_status`: `P` posted, `U` unposted, `N` other. The API shows it as `documentStatus` (`P`/`U`) in rootview.
- Release = post, Revert = unpost, Delete requires Unposted, Edit requires Unposted. Details: [TRANSACTION_LIFECYCLE.md](TRANSACTION_LIFECYCLE.md).

## 2. Ledger and sub-ledger
- GL master is `fingl`; sub-ledger master is `finsl`; mapping is `finsl_gl`. Site mapping is `fingl_site` and `finsl_gl_site`.
- `fingl.slapp` = sub-ledger applicable; `fingl.costapp` = site (cost-centre) applicable. Combination Site=No with SubLedger=Yes is unsupported.
- GL types (`GlAccountType`, `fingl.type`): ASSET `A`, LIABILITY `L`, INCOME `I`, EXPENSE `E`.
- Expense and Income ledgers must always be site applicable.
- Extinct sub-ledgers (`finsl.ext='Y'`) are not offered by the app; selection filters them out (`ExtinctPartyFilter`).
- Details: [LEDGER_AND_SUBLEDGER.md](../modules/master/LEDGER_AND_SUBLEDGER.md).

## 3. Site and OU applicability
- Queries filter by `admou_code IN (...)` and reference-site `ReferenceSiteCode IN (ownerSiteCodes)`. There is no tenant column in the DB; multi-tenancy is an API-side concern (`api.tenant.active`, `api.tenant.multiTenantNames`).
- Allocate Sites popup: pending amount must be 0 before OK.

## 4. Debit / credit behaviour
- Pending documents in `v_pending_adj`: AP-side documents use `debit_credit='C'`; AR-side use `'D'`. Observed `entype` values: `JDT`, `JMD`, `VDP`.
- An AP Voucher posted "On Account" (advance) creates a debit-side pending document, which is how AR shortfalls are backfilled (`ApVoucherArBackfillStrategy`). An AR Voucher creates `debit_credit='C'` documents, used for AP shortfalls (`ArVoucherApBackfillStrategy`).

## 5. Adjustment (`fintag`)
- A tagged document cannot be reverted, deleted or unposted until untagged. See [DOCUMENT_ADJUSTMENT.md](../modules/finance/DOCUMENT_ADJUSTMENT.md).
- `v_pending_adj` lists only posted documents (`finpost.release_status='P'`).

## 6. Cash vs Bank
- Cash: payments cannot be post-dated ("Post dated entries are not allowed for cash transactions").
- Bank: future dates allowed within the same accounting year; NEFT/RTGS instrument date cannot be later than the entry date; Cheque may be post-dated. See [CASH_BANK.md](../modules/finance/CASH_BANK.md).

## 7. Accounting year and dates
- Voucher date must fall inside an open accounting period (`admyear`, `admou_year`). The app validates via `POST /vouchers/{seg}/validations/voucherdate` with `OldYCODE`.
- Date-in-year rule mirrors `FinVchMainBaseValidator`: inclusive on both ends, no timezone conversion (`AccountingPeriodResolver`). Never use `LocalDate.now()` as an Edit date; use the resolver.
- `finance.backdate.max.days=58` (finance.properties, staging).

## 8. Document numbering (doc scheme)
- Scheme tables: `admdocscheme` (width, manual flag), `admlastdoc` (last number). A scheme is exhausted at `10^width - 1`.
- Modes (`DocSchemeMode`): AUTO (auto-numbered, non-test, numbers left), MANUAL (`manual='Y'`), EXHAUSTED (full scheme, test-named preferred). Test schemes: `AR AP Test`, `GV Test` (config `docscheme.test.*`); provisioning only on envs listed in `docscheme.provision.allowed.envs` (currently `clone-staging`).

## 9. TDS (AP)
- `deductTDS=true` fills `tdsTypeCode`, `tdsRate`, `tdsAppAmt`, `tdsAmt`, `tdsGrossAmt`, `tdsRoundOffAmt`, `netPayable` and `autoCreatedJournalDocSchemeCode`; otherwise all null.
- Non-TDS advance must pick a vendor that is not TDS-applicable (`finsl.tds_app`, vendor `tdsapplicable`). A past defect picked a TDS vendor for a non-TDS advance (fixed, not re-run as of 2026-10-30).
- Rounding configurable: `api.pending.tdsRoundoff=CEILING`.

## 10. Approval
- Entity-level workflow may hold a saved voucher unposted until approvers act. AP only today. See [APPROVAL_WORKFLOW.md](../modules/finance/APPROVAL_WORKFLOW.md).

## 11. System vs user masters and tenant boundaries
- TODO(verify): the framework does not distinguish "system" vs "user" masters in code reviewed. Data ownership is handled by claims (`DataClaims`, `DocumentReservationRegistry`), not by master type.

## Known pitfalls
- Server refusals seen: `'cashBankGL' cannot be null`, `Net Amount cannot be 0`, `Amount cannot be 0 or negative`, "Document adjustment is mandatory for non advance type payment voucher".
- GV business refusals come back as HTTP 200 with the message inside `result[].item3`.

## Source of Truth
`GlAccountType`, `GlLineType`, `DocSchemeResolver`, `AccountingPeriodResolver`, `DocumentAdjustmentFlow`, `ApVoucherApiClient`, `GeneralVoucherApiClient`, `finance.properties`, `docs/approval/session-changes-2026-11-03.md`.

## Status
Partially Verified

## Last Reviewed
2026-11-19

## Known Gaps
No product specification was available; rules in sections 4, 6 and 9 come from code comments and observed responses. System/user master distinction not found in code.
