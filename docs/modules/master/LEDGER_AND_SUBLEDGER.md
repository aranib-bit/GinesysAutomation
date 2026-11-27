# Ledger and Sub-ledger

## Flags and types
- `fingl.type`: `A` asset, `L` liability, `I` income, `E` expense (`GlAccountType`).
- `fingl.slapp` (sub-ledger applicable) and `fingl.costapp` (site applicable) define the GV line type (`GlLineType`):
  | Line type | Site | Sub-ledger |
  |---|---|---|
  | `TYPE1_NONE` | No | No |
  | Type2 (site only) | Yes | No |
  | Type3 (site + sub-ledger) | Yes | Yes |
  Site=No with SubLedger=Yes is unsupported.
- Expense/Income: always site applicable, so only Type2/Type3. Asset/Liability baseline is `TYPE1_NONE`.

## Mappings
- Valid sub-ledgers for a Type3 GL: `finsl_gl`. Valid sites for Type2/Type3: `fingl_site` and `finsl_gl_site`.
- Source type for cash/bank ledgers: B or C; GL master creation via API is `srctype 'G'` only.
- Extinct sub-ledgers: `finsl.ext='Y'` are not offered in the app; filter with `ExtinctPartyFilter` and `finsl.ext='N'`.
- Class: AP sub-ledger lookup is Customer-classified (`classType='C'`) for the AR backfill (`ApVoucherApiClient.resolveSubLedger`).
- Selection mode: `subledger.selection.mode=NATIVE` (finance.properties).

## Authority
The DB (`fingl`) decides a GL's type; Excel `Expected GL Type` is only a soft assertion.

## API
Lookups `/ledgers`, `/ledgers/cashbankledgers`, `/subledgers` (all pages), cost-centre sites (`fetchCostCenterSites`), `fetchSubLedgers`. Negative scenario example: `FETCH_SUB_LEDGERS_NEGATIVE_INVALID_SITE`.

Sub-ledger masters (Vendor, Customer, Sub Ledger Other/Employee, Channel): see [SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md](SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md) (target design: scenario enum + BiPredicate, leveled DB validation, `StepExecutor` report tree) and [SUBLEDGER_REVIEW_AND_REVISED_PLAN.md](SUBLEDGER_REVIEW_AND_REVISED_PLAN.md) (review and corrections). Worked example: [MASTER_CREATE_TEST_EXAMPLE.md](../../examples/MASTER_CREATE_TEST_EXAMPLE.md). UI validation of the master forms (required for every new master test; Planned, not implemented): [SUBLEDGER_UI_VALIDATION_PLAN.md](SUBLEDGER_UI_VALIDATION_PLAN.md).

## Source of Truth
`GlAccountType`, `GlLineType`, `GeneralVoucherCombinations`, `LedgerApiClient`, `SubLedgerOthersApiClient`, `FinanceVoucherLookupClient`.

## Status
Partially Verified

## Last Reviewed
2026-11-20

## Known Gaps
Type2 enum constant name not read; sub-ledger class codes beyond `C` not documented.
